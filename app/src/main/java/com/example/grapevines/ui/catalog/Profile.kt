package com.example.grapevines.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.grapevines.R

@Composable
internal fun Profile(local: Boolean, change: (Boolean) -> Unit, restart: () -> Unit) {
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(76.dp).background(colors.surfaceVariant, CircleShape), Alignment.Center) {
                Text("КП", style = type.titleLarge)
            }
            Column(Modifier.weight(1f).padding(start = 20.dp)) {
                Text("Константин Пархомцев", style = type.titleLarge)
                Text("@konstantin.p", Modifier.padding(top = 6.dp), colors.onSurfaceVariant, style = type.bodyMedium)
            }
            IconButton({}) {
                Icon(painterResource(R.drawable.gv_settings), stringResource(R.string.settings), Modifier.size(24.dp))
            }
        }
        Text(stringResource(R.string.profile_location), Modifier.padding(top = 24.dp), style = type.bodyMedium)
        Text(stringResource(R.string.profile_bio), Modifier.padding(top = 6.dp), colors.onSurfaceVariant, style = type.bodyMedium)
        Row(Modifier.padding(top = 32.dp, bottom = 36.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("12" to R.string.notes, "4" to R.string.in_saved, "26" to R.string.ratings).forEach { (count, title) ->
                Column(Modifier.weight(1f)) {
                    Text(count, style = type.titleLarge)
                    Text(stringResource(title), Modifier.padding(top = 6.dp), colors.onSurfaceVariant, style = type.bodySmall)
                }
            }
        }
        HorizontalDivider()
        Text(stringResource(R.string.settings), Modifier.padding(top = 28.dp, bottom = 26.dp), style = type.titleLarge)
        Setting(R.string.notifications, R.string.notification_hint)
        Setting(R.string.sync, R.string.sync_hint)
        Setting(R.string.demo, R.string.demo_hint, local, change)
        OutlinedButton(restart, Modifier.fillMaxWidth().padding(vertical = 12.dp).heightIn(min = 48.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant)) {
            Text(stringResource(R.string.restart))
        }
        HorizontalDivider()
        Text(stringResource(R.string.about_title), Modifier.padding(top = 28.dp, bottom = 16.dp), style = type.titleLarge)
        Text(stringResource(R.string.about_description), style = type.bodyMedium)
        HorizontalDivider(Modifier.padding(vertical = 24.dp))
        val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
        Text(stringResource(R.string.version, version.orEmpty()), Modifier.align(Alignment.CenterHorizontally),
            colors.onSurfaceVariant, style = type.bodySmall)
        Text("18+", Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp, bottom = 32.dp),
            colors.onSurfaceVariant, style = type.bodySmall)
    }
}

@Composable
private fun Setting(title: Int, hint: Int, checked: Boolean = false, change: ((Boolean) -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().heightIn(min = 78.dp)
        .toggleable(checked, enabled = change != null, role = Role.Switch) { change?.invoke(it) },
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(hint), Modifier.padding(top = 4.dp), colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        Box(Modifier.size(52.dp, 32.dp).background(if (checked) colors.primary else colors.surfaceVariant, CircleShape)
            .padding(4.dp), contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart) {
            Box(Modifier.size(24.dp).background(if (checked) colors.background else colors.onSurfaceVariant, CircleShape))
        }
    }
    HorizontalDivider()
}
