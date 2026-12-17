package com.example.grapevines.ui.catalog

import android.app.Application
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.grapevines.R
import com.example.grapevines.data.WineDatabase
import com.example.grapevines.data.WineOpinion
import com.example.grapevines.data.WineSnapshot
import kotlinx.coroutines.launch

private fun Wine.snapshot() = WineSnapshot(name, winery, country, year, image, rating, reviews)

private fun WineOpinion.onlineId(): Pair<OnlineCategory, Int>? {
    val parts = wineKey.split(':')
    if (parts.size != 3 || parts[0] != "sampleapis") return null
    val source = OnlineCategory.entries.find { it.endpoint == parts[1] } ?: return null
    return source to (parts[2].toIntOrNull() ?: return null)
}

internal fun WineOpinion.savedWine(): Wine? {
    val (source, id) = onlineId() ?: return null
    val data = snapshot ?: return null
    return Wine(id.toString(), source.category, data.name, data.winery, data.country, data.year,
        data.image, rating = data.rating, reviews = data.reviews, source = source)
}

internal class WineOpinions(application: Application) : AndroidViewModel(application) {
    private val dao = WineDatabase.get(application).opinions()
    private val repository = CatalogRepository(application)
    var rows by mutableStateOf<Map<String, WineOpinion>?>(null)
        private set
    var restoring by mutableStateOf(false)
        private set
    var restoreFailed by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            dao.observeAll().collect { records ->
                val initial = rows == null
                rows = records.associateBy { it.wineKey }
                if (initial) restoreBookmarks()
            }
        }
    }

    // Version 1 stored only the key. Resolve it from Room first, then SampleAPIs.
    fun restoreBookmarks() {
        if (restoring) return
        val missing = rows.orEmpty().values.filter { it.favorite && it.snapshot == null && it.onlineId() != null }
        if (missing.isEmpty()) return
        restoring = true
        restoreFailed = false
        viewModelScope.launch {
            try {
                for (item in missing) {
                    val (source, id) = item.onlineId() ?: continue
                    val wine = loadWineData { repository.wine(source, id) }
                    if (wine == null) restoreFailed = true
                    else dao.attachSnapshot(item.wineKey, wine.asWine(source).snapshot())
                }
            } finally {
                restoring = false
            }
        }
    }

    fun toggle(wine: Wine) {
        viewModelScope.launch {
            dao.toggleFavorite(wine.key, if (wine.source == null) null else wine.snapshot())
        }
    }

    fun rate(wine: Wine, score: Int?) {
        viewModelScope.launch { dao.rate(wine.key, score) }
    }
}

@Composable
internal fun RatingButton(wine: Wine, opinions: WineOpinions) {
    var choosing by rememberSaveable(wine.key) { mutableStateOf(false) }
    val score = opinions.rows?.get(wine.key)?.score
    TextButton(onClick = { choosing = true }, enabled = opinions.rows != null,
        contentPadding = PaddingValues(0.dp)) {
        Score(wine, score)
    }
    if (!choosing) return
    AlertDialog(
        onDismissRequest = { choosing = false },
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(stringResource(R.string.your_rating)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(wine.name, style = MaterialTheme.typography.bodyLarge)
                Row(Modifier.fillMaxWidth()) {
                    for (value in 1..5) {
                        TextButton(
                            onClick = {
                                opinions.rate(wine, value)
                                choosing = false
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                                RatingStar(value <= (score ?: 0), 26)
                                Text(value.toString())
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton({ choosing = false }) { Text(stringResource(R.string.cancel_rating)) }
        },
        dismissButton = {
            if (score != null) TextButton({
                opinions.rate(wine, null)
                choosing = false
            }) { Text(stringResource(R.string.remove_rating)) }
        }
    )
}

@Composable
internal fun RatingStar(filled: Boolean, size: Int) {
    Icon(painterResource(if (filled) R.drawable.gv_star_filled else R.drawable.gv_star),
        stringResource(R.string.score), Modifier.size(size.dp), tint = androidx.compose.ui.graphics.Color(0xFFD7C60F))
}
