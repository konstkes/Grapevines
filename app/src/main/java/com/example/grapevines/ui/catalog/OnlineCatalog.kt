package com.example.grapevines.ui.catalog

import android.content.res.Configuration
import androidx.annotation.PluralsRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.grapevines.R
import kotlinx.coroutines.flow.first
import java.util.Locale

private const val Missing = "—"
private fun String?.display() = this?.takeIf { it.isNotBlank() } ?: Missing

// The default strings are Russian even on devices with an English system locale.
@Composable
private fun countText(@PluralsRes id: Int, count: Int): String {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val resources = remember(context, config) {
        val russian = Configuration(config).apply { setLocale(Locale.forLanguageTag("ru")) }
        context.createConfigurationContext(russian).resources
    }
    return resources.getQuantityString(id, count, count)
}

@Composable
internal fun CatalogGrid(local: Boolean, samples: List<Wine>?, model: OnlineCatalogModel,
    opinions: WineOpinions, open: (Wine) -> Unit) {
    var filter by rememberSaveable(local) { mutableStateOf<WineCategory?>(null) }
    val sources = if (local) emptyList() else OnlineCategory.entries.filter { filter == null || it.category == filter }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        SearchBarPlaceholder()
        CategoryRow(local, filter) { filter = it }
        key(local, filter) {
            val states = sources.associateWith(model::state)
            val items = remember(samples, local, filter, states) {
                if (local) samples.orEmpty().filter { filter == null || it.category == filter }
                else states.flatMap { (source, state) ->
                    state.wines.mapIndexed { index, wine -> index to wine.asWine(source) }
                }.sortedBy { it.first }.map { it.second }
            }
            val grid = rememberLazyGridState()
            val loading = states.values.any { it.loading } || (local && samples == null)
            val failures = states.filterValues { it.failedPage != null }
            val refreshError = failures.values.any { it.failedPage == 1 }
            LaunchedEffect(refreshError) { if (refreshError) grid.scrollToItem(0) }
            LaunchedEffect(states) {
                val pending = states.filterValues { !it.loading && it.failedPage == null && it.nextPage != null }
                pending.filterValues { it.nextPage == 1 }.keys.forEach { model.load(it, 1) }
                val more = pending.filterValues { it.nextPage != 1 }
                if (more.isNotEmpty() && !loading) {
                    snapshotFlow { grid.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
                        .first { it >= items.size - 4 }
                    more.forEach { (source, state) -> model.load(source, requireNotNull(state.nextPage)) }
                }
            }
            val retry = { failures.forEach { (source, state) -> model.load(source, requireNotNull(state.failedPage)) } }
            val content: @Composable () -> Unit = {
                LazyVerticalGrid(GridCells.Fixed(2), state = grid,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                    modifier = Modifier.fillMaxSize()) {
                    if (refreshError) item(span = { GridItemSpan(maxLineSpan) }) { RequestError(retry) }
                    wineTiles(items, opinions, open)
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        when {
                            loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                            !refreshError && failures.isNotEmpty() -> RequestError(retry)
                            failures.isEmpty() && items.isEmpty() -> Text(stringResource(R.string.empty_wines))
                        }
                    }
                }
            }
            if (local) content() else PullToRefreshBox(
                isRefreshing = items.isNotEmpty() && states.values.any { it.loadingPage == 1 },
                onRefresh = { sources.forEach { model.load(it, 1) } }
            ) { content() }
        }
    }
}

@Composable
internal fun Favorites(local: Boolean, samples: List<Wine>?, model: OnlineCatalogModel,
    opinions: WineOpinions, open: (Wine) -> Unit) {
    val rows = opinions.rows
    var filter by rememberSaveable(local) { mutableStateOf<WineCategory?>(null) }
    val cached = if (local) samples.orEmpty() else OnlineCategory.entries.flatMap { source ->
        model.state(source).wines.map { it.asWine(source) }
    }
    val favorites = remember(cached, rows, local) {
        val current = cached.associateBy { it.key }
        rows.orEmpty().values.filter { it.favorite }.mapNotNull { row ->
            current[row.wineKey] ?: if (local) null else row.savedWine()
        }
    }
    val visible = favorites.filter { filter == null || filter == it.category }
    val loading = rows == null || if (local) samples == null else opinions.restoring
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.saved), Modifier.weight(1f), style = MaterialTheme.typography.headlineLarge)
            Text(countText(R.plurals.favorites_count, visible.size),
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        CategoryRow(local, filter) { filter = it }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (!local && opinions.restoreFailed) RequestError(opinions::restoreBookmarks)
        if (visible.isEmpty() && !loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(if (favorites.isEmpty()) R.string.empty_favorites else R.string.empty_wines),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        } else key(filter) {
            LazyVerticalGrid(GridCells.Fixed(2), horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)) {
                wineTiles(visible, opinions, open)
            }
        }
    }
}

private fun LazyGridScope.wineTiles(wines: List<Wine>, opinions: WineOpinions, open: (Wine) -> Unit) {
    items(wines, key = { it.key }) { wine ->
        WineTile(wine, opinions) { open(wine) }
    }
}

@Composable
private fun CategoryRow(local: Boolean, filter: WineCategory?, select: (WineCategory?) -> Unit) {
    val categories = if (local) WineCategory.entries.filter { it.color != null }
        else OnlineCategory.entries.map { it.category }
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Four visible chips share the width minus three gaps. Extra categories scroll.
        val chipSpace = maxWidth - 24.dp
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 11.dp, bottom = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (listOf(null) + categories).forEach { option ->
                val active = option == filter
                val fraction = when (option) {
                    null -> 62
                    WineCategory.RED -> 106
                    WineCategory.WHITE -> 88
                    else -> 100
                }
                Box(Modifier.heightIn(min = 42.dp).clickable { select(option) },
                    contentAlignment = Alignment.Center) {
                    Text(stringResource(option?.title ?: R.string.all),
                        Modifier.widthIn(min = chipSpace * (fraction / 356f))
                            .background(if (active) colors.primary else colors.surfaceContainer, shape)
                            .border(1.dp, if (active) colors.primary else colors.outline, shape)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        if (active) colors.onPrimary else colors.primary, style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun SearchBarPlaceholder() {
    val colors = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceContainer).clickable(role = androidx.compose.ui.semantics.Role.Button) {}
            .padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.gv_search), null, Modifier.size(24.dp), colors.onSurfaceVariant)
            Text(stringResource(R.string.search_hint), Modifier.padding(start = 24.dp), colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton({}, Modifier.size(56.dp).background(colors.surfaceContainer, RoundedCornerShape(16.dp))) {
            Icon(painterResource(R.drawable.gv_filters), stringResource(R.string.filters), Modifier.size(24.dp))
        }
    }
}

@Composable
private fun Bottle(wine: Wine, opinions: WineOpinions, large: Boolean = false) {
    val placeholder = painterResource(if (wine.category == WineCategory.WHITE ||
        wine.category == WineCategory.CHAMPAGNE) R.drawable.gv_white else R.drawable.gv_red)
    Box(Modifier.fillMaxWidth().height(if (large) 292.dp else 202.dp)
        .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(if (large) 20.dp else 16.dp)),
        contentAlignment = Alignment.Center) {
        AsyncImage(wine.image, null, placeholder = placeholder, fallback = placeholder, error = placeholder,
            modifier = Modifier.fillMaxWidth().height(if (large) 261.dp else 180.dp))
        val favorite = opinions.rows?.get(wine.key)?.favorite == true
        IconToggleButton(favorite, { opinions.toggle(wine) },
            Modifier.align(Alignment.TopEnd).padding(if (large) 5.dp else 0.dp),
            enabled = opinions.rows != null) {
            Icon(painterResource(if (favorite) R.drawable.gv_bookmark_filled else R.drawable.gv_bookmark),
                stringResource(if (favorite) R.string.favorite_remove else R.string.favorite_add), Modifier.size(22.dp))
        }
    }
}

@Composable
private fun WineTile(wine: Wine, opinions: WineOpinions, open: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = open)) {
        Bottle(wine, opinions)
        Text(wine.name, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${wine.country.display()} · ${wine.year.display()}", Modifier.padding(top = 2.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Score(wine, opinions.rows?.get(wine.key)?.score)
            Spacer(Modifier.width(16.dp))
            ReviewsCount(wine)
        }
    }
}

@Composable
internal fun Score(wine: Wine, personal: Int?) {
    val average = wine.rating.display().replace('.', ',')
    Row(verticalAlignment = Alignment.CenterVertically) {
        RatingStar(personal != null, 18)
        Text(if (personal == null) average else "$personal ($average)", Modifier.padding(start = 6.dp),
            style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun ReviewsCount(wine: Wine) {
    val count = wine.reviews?.toIntOrNull()
    Text(if (count == null) Missing else countText(R.plurals.review_count, count),
        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
        maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
internal fun Details(wine: Wine?, opinions: WineOpinions, loading: Boolean, retry: (() -> Unit)? = null, back: () -> Unit) {
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize()) {
        BrandHeader(back)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 32.dp)) body@{
            if (wine == null) {
                when {
                    loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    retry != null -> RequestError(retry)
                    else -> Text(stringResource(R.string.wine_not_found))
                }
                return@body
            }
            Bottle(wine, opinions, large = true)
            Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(wine.name, Modifier.weight(1f).padding(end = 8.dp), style = type.headlineLarge)
                RatingButton(wine, opinions)
            }
            Row(Modifier.padding(top = 8.dp)) {
                Text(listOf(wine.category.color, wine.sweetness, wine.grapes).joinToString(" · ") { it.display() },
                    Modifier.weight(1f).padding(end = 8.dp), colors.onSurfaceVariant, style = type.bodyMedium)
                ReviewsCount(wine)
            }
            Text(stringResource(R.string.description), Modifier.padding(top = 20.dp, bottom = 14.dp), style = type.titleLarge)
            Attributes(R.string.wine_color, wine.category.color, R.string.sugar, wine.sweetness)
            Attributes(R.string.variety, wine.grapes, R.string.wine_winery, wine.winery)
            Attributes(R.string.vintage, wine.year, R.string.city_country, "$Missing, ${wine.country.display()}")
            Column(Modifier.padding(top = 14.dp).fillMaxWidth()
                .background(colors.surfaceContainer, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(stringResource(R.string.editor), style = type.titleMedium)
                Text(Missing, Modifier.padding(top = 6.dp), style = type.bodyMedium)
            }
            Text(stringResource(R.string.reviews), Modifier.padding(top = 28.dp), style = type.titleLarge)
            Text(Missing, Modifier.padding(top = 16.dp), colors.onSurfaceVariant, style = type.bodyMedium)
        }
    }
}

@Composable
private fun Attributes(left: Int, a: String?, right: Int, b: String?) {
    Row(Modifier.heightIn(min = 48.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        listOf(left to a, right to b).forEach { (label, value) ->
            Column(Modifier.weight(1f)) {
                Text(stringResource(label), color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall)
                Text(value.display(), Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun RequestError(retry: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.wine_error), style = MaterialTheme.typography.bodyMedium)
        TextButton(retry) { Text(stringResource(R.string.retry_wines)) }
    }
}
