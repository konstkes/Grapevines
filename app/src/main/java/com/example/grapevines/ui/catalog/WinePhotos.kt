package com.example.grapevines.ui.catalog

import android.app.Application
import android.database.sqlite.SQLiteException
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.util.AtomicFile
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.util.tryWrite
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.grapevines.R
import com.example.grapevines.data.PhotoDatabase
import com.example.grapevines.data.WinePhotoRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

internal class WinePhotos(application: Application) : AndroidViewModel(application) {
    private val dao = PhotoDatabase.get(application).photos()
    var savingKey by mutableStateOf<String?>(null)
        private set
    var error by mutableStateOf<Pair<String, Int>?>(null)
        private set
    var added by mutableStateOf<Pair<String, Long>?>(null)
        private set

    fun observe(key: String) = dao.observe(key)

    fun shown() {
        added = null
    }

    fun attach(key: String, uris: List<Uri>) {
        if (uris.isEmpty()) return
        change(key, R.string.photo_error) {
            var firstId: Long? = null
            for (uri in uris) {
                try {
                    val id = dao.add(copyPhoto(key, uri))
                    if (firstId == null) firstId = id
                } catch (_: IOException) {
                    error = key to R.string.photo_error
                } catch (_: SecurityException) {
                    error = key to R.string.photo_error
                }
            }
            firstId?.let { added = key to it }
        }
    }

    fun remove(photo: WinePhotoRecord) {
        change(photo.wineKey, R.string.photo_delete_error) {
            withContext(Dispatchers.IO) {
                val file = File(getApplication<Application>().filesDir, photo.relativePath)
                if (file.exists() && !file.delete()) throw IOException("Cannot remove photo")
            }
            dao.remove(photo)
        }
    }

    private fun change(key: String, message: Int, action: suspend () -> Unit) {
        if (savingKey != null) return
        savingKey = key
        error = null
        added = null
        viewModelScope.launch {
            try {
                action()
            } catch (_: IOException) {
                error = key to message
            } catch (_: SecurityException) {
                error = key to message
            } catch (_: SQLiteException) {
                error = key to message
            } finally {
                savingKey = null
            }
        }
    }

    private suspend fun copyPhoto(key: String, uri: Uri) = withContext(Dispatchers.IO) {
        val context = getApplication<Application>()
        val request = ImageRequest.Builder(context)
            .data(uri)
            .size(1600, 1600)
            .allowHardware(false)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .build()
        val image = context.imageLoader.execute(request).drawable as? BitmapDrawable
            ?: throw IOException("Cannot decode selected photo")
        val path = "wine-photos/${UUID.randomUUID()}.jpg"
        AtomicFile(File(context.filesDir, path)).tryWrite { output ->
            if (!image.bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)) {
                throw IOException("Cannot encode photo")
            }
        }
        WinePhotoRecord(key, path)
    }
}

@Composable
internal fun WineGallery(
    key: String,
    photos: WinePhotos,
    imageSize: Modifier,
    original: @Composable () -> Unit
) {
    val picker = rememberLauncherForActivityResult(PickMultipleVisualMedia()) { uris ->
        photos.attach(key, uris)
    }
    val records by remember(key, photos) { photos.observe(key) }.collectAsState(initial = null)
    val items = records ?: return original()
    val pager = rememberPagerState { items.size + 1 }
    var pending by remember(key) { mutableStateOf<WinePhotoRecord?>(null) }
    LaunchedEffect(photos.added, items) {
        val target = photos.added?.takeIf { it.first == key } ?: return@LaunchedEffect
        val index = items.indexOfFirst { it.id == target.second }
        if (index >= 0) {
            pager.scrollToPage(index + 1)
            photos.shown()
        }
    }
    val selected = items.getOrNull(pager.currentPage - 1)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(
            state = pager,
            modifier = imageSize,
            key = { page -> if (page == 0) 0L else items[page - 1].id }
        ) { page ->
            if (page == 0) original() else PersonalPhoto(items[page - 1], imageSize)
        }
        if (items.isNotEmpty()) {
            Text(
                stringResource(R.string.photo_count, pager.currentPage + 1, items.size + 1),
                style = MaterialTheme.typography.labelMedium
            )
        }
        Row(horizontalArrangement = Arrangement.Center) {
            OutlinedButton(
                enabled = photos.savingKey == null,
                onClick = { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
            ) {
                Text(stringResource(if (photos.savingKey == key) R.string.photo_saving else R.string.photo_attach))
            }
            if (selected != null) {
                TextButton(
                    enabled = photos.savingKey == null && !pager.isScrollInProgress,
                    onClick = { pending = selected }
                ) {
                    Text(stringResource(R.string.photo_delete), color = MaterialTheme.colorScheme.error)
                }
            }
        }
        photos.error?.takeIf { it.first == key }?.let {
            Text(stringResource(it.second), color = MaterialTheme.colorScheme.error)
        }
    }
    pending?.let { photo ->
        AlertDialog(
            onDismissRequest = { pending = null },
            text = { Text(stringResource(R.string.photo_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    photos.remove(photo)
                }) { Text(stringResource(R.string.photo_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text(stringResource(R.string.photo_cancel)) }
            }
        )
    }
}

@Composable
private fun PersonalPhoto(photo: WinePhotoRecord, modifier: Modifier) {
    var failed by remember(photo) { mutableStateOf(false) }
    if (failed) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.photo_unavailable))
        }
        return
    }
    val context = LocalContext.current
    AsyncImage(
        model = File(context.filesDir, photo.relativePath),
        contentDescription = stringResource(R.string.photo_attached),
        modifier = modifier,
        onError = { failed = true }
    )
}
