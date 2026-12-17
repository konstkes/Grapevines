package com.example.grapevines.ui.catalog

import android.content.res.AssetManager
import androidx.annotation.StringRes
import com.example.grapevines.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

internal enum class WineCategory(@StringRes val title: Int, val color: String?) {
    RED(R.string.catalog_tab_red, "Красное"),
    WHITE(R.string.catalog_tab_white, "Белое"),
    ROSE(R.string.catalog_tab_rose, "Розовое"),
    CHAMPAGNE(R.string.catalog_tab_champagne, null),
    ORANGE(R.string.catalog_tab_orange, "Оранжевое")
}

internal data class Wine(
    val id: String,
    val category: WineCategory,
    val name: String,
    val winery: String,
    val country: String?,
    val year: String?,
    val image: String?,
    val sweetness: String? = null,
    val grapes: String? = null,
    val rating: String? = null,
    val reviews: String? = null,
    val source: OnlineCategory? = null
) {
    val key get() = if (source == null) "local:$id" else "sampleapis:${source.endpoint}:$id"
}

internal fun OnlineWine.asWine(source: OnlineCategory): Wine {
    // SampleAPIs supplies a region, not a city. Only an explicit vintage is a year.
    val year = Regex("""\b(?:19|20)\d{2}$""").find(name)?.value
    return Wine(id.toString(), source.category, name, winery,
        region.substringBefore('·').trim().ifBlank { null }, year, imageUrl,
        rating = rating, reviews = reviews, source = source)
}

internal suspend fun loadSamples(assets: AssetManager): List<Wine> = withContext(Dispatchers.IO) {
    val rows = assets.open("wines.json").bufferedReader().use { JSONArray(it.readText()) }
    List(rows.length()) { index ->
        val row = rows.getJSONObject(index)
        val grapes = row.getJSONArray("grapes")
        Wine(
            id = row.getString("id"),
            category = WineCategory.entries.first { it.color == row.getString("color") },
            name = row.getString("name"),
            winery = row.getString("producer"),
            country = row.getString("country"),
            year = if (row.isNull("year")) null else row.getInt("year").toString(),
            image = "file:///android_asset/${row.getString("file")}",
            sweetness = row.getString("sweetness").replaceFirstChar { it.uppercase() },
            grapes = (0 until grapes.length()).joinToString(", ") { grapes.getString(it) }
        )
    }
}
