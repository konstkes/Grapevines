package com.example.grapevines.ui.catalog

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import com.example.grapevines.R
import kotlinx.coroutines.delay

private enum class Tab(val label: Int, val icon: Int) {
    FEED(R.string.feed, R.drawable.gv_feed),
    CATALOG(R.string.catalog, R.drawable.gv_search),
    SAVED(R.string.saved, R.drawable.gv_bookmark),
    PROFILE(R.string.profile, R.drawable.gv_profile)
}

@Composable
internal fun WineCatalog(onRestart: () -> Unit, onRouteChanged: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("catalog", 0) }
    var local by remember { mutableStateOf(prefs.getBoolean("demo", false)) }
    var starting by rememberSaveable { mutableStateOf(true) }
    val model: OnlineCatalogModel = viewModel()
    val opinions: WineOpinions = viewModel()
    val samples by produceState<List<Wine>?>(null, local) {
        if (local && value == null) value = loadSamples(context.assets)
    }
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    LaunchedEffect(entry) { entry?.destination?.route?.let(onRouteChanged) }
    Surface(Modifier.fillMaxSize()) {
        if (starting) {
            LaunchedEffect(Unit) {
                delay(850)
                starting = false
            }
            Box(contentAlignment = Alignment.Center) {
                Image(painterResource(R.drawable.gv_mark), "Grapevines", Modifier.size(120.dp))
            }
        } else {
            NavHost(nav, startDestination = "catalog", modifier = Modifier.windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))) {
                composable("catalog") {
                    var tab by rememberSaveable { mutableStateOf(Tab.CATALOG) }
                    val holder = rememberSaveableStateHolder()
                    Column(Modifier.fillMaxSize()) {
                        BrandHeader()
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            val stateKey = if (tab == Tab.CATALOG || tab == Tab.SAVED) "${tab.name}:$local" else tab.name
                            holder.SaveableStateProvider(stateKey) {
                                val open: (Wine) -> Unit = { wine ->
                                    val route = wine.source?.let { "online/${it.name}/${wine.id}" } ?: "wine/${wine.id}"
                                    nav.navigate(route) { launchSingleTop = true }
                                }
                                when (tab) {
                                    Tab.FEED -> Text(stringResource(R.string.in_development),
                                        Modifier.align(Alignment.Center), style = MaterialTheme.typography.bodyLarge)
                                    Tab.SAVED -> Favorites(local, samples, model, opinions, open)
                                    Tab.PROFILE -> Profile(local, {
                                        local = it
                                        prefs.edit().putBoolean("demo", it).apply()
                                    }, onRestart)
                                    Tab.CATALOG -> CatalogGrid(local, samples, model, opinions, open)
                                }
                            }
                        }
                        BottomBar(tab) { tab = it }
                    }
                }
                composable("wine/{wineId}") { route ->
                    val id = route.arguments?.getString("wineId")
                    Details(samples?.find { it.id == id }, opinions, loading = samples == null) { nav.navigateUp() }
                }
                composable("online/{category}/{wineId}") { route ->
                    val args = requireNotNull(route.arguments)
                    val source = OnlineCategory.valueOf(requireNotNull(args.getString("category")))
                    val id = requireNotNull(args.getString("wineId")).toInt()
                    val cached = model.state(source).wines.find { it.id == id }
                    var attempt by remember { mutableIntStateOf(0) }
                    var loading by remember { mutableStateOf(true) }
                    val saved = opinions.rows?.get("sampleapis:${source.endpoint}:$id")?.savedWine()
                    var fetched by remember(source, id) { mutableStateOf<Wine?>(null) }
                    LaunchedEffect(source, id, cached, saved, attempt) {
                        if (cached != null || saved != null) {
                            fetched = cached?.asWine(source) ?: saved
                        } else if (fetched == null) {
                            loading = true
                            fetched = loadWineData { CatalogRepository(context).wine(source, id) }?.asWine(source)
                        }
                        loading = false
                    }
                    Details(fetched, opinions, loading, { attempt++ }) { nav.navigateUp() }
                }
            }
        }
    }
}

@Composable
internal fun BrandHeader(back: (() -> Unit)? = null) {
    val density = LocalDensity.current
    val top = with(density) { WindowInsets.safeDrawing.getTop(this).toDp() }
    Box(Modifier.fillMaxWidth().padding(top = (top - 24.dp).coerceAtLeast(0.dp)).height(96.dp),
        contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.gv_word), "Grapevines", Modifier.width(144.dp))
        if (back != null) {
            IconButton(back, Modifier.align(Alignment.CenterStart).padding(start = 8.dp)) {
                Icon(painterResource(R.drawable.gv_back), stringResource(R.string.catalog_back), Modifier.size(24.dp))
            }
            IconButton({}, Modifier.align(Alignment.CenterEnd).padding(end = 8.dp)) {
                Icon(painterResource(R.drawable.gv_more), stringResource(R.string.more), Modifier.size(24.dp))
            }
        }
    }
}

@Composable
private fun BottomBar(selected: Tab, select: (Tab) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().heightIn(min = 93.dp)) {
        Tab.entries.forEach { tab ->
            val active = selected == tab
            Column(
                Modifier.weight(1f).selectable(active, role = Role.Tab) { select(tab) }
                    .padding(top = 10.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.size(64.dp, 32.dp).background(
                    if (active) colors.primary else colors.background, CircleShape),
                    contentAlignment = Alignment.Center) {
                    Icon(painterResource(tab.icon), null, Modifier.size(24.dp),
                        tint = if (active) colors.onPrimary else colors.onSurfaceVariant)
                }
                Text(stringResource(tab.label), Modifier.padding(top = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) colors.primary else colors.onSurfaceVariant)
            }
        }
    }
}
