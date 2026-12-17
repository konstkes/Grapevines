package com.example.grapevines.ui.catalog

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

internal enum class OnlineCategory(val category: WineCategory, val endpoint: String) {
    RED(WineCategory.RED, "reds"),
    WHITE(WineCategory.WHITE, "whites"),
    ROSE(WineCategory.ROSE, "rose"),
    SPARKLING(WineCategory.CHAMPAGNE, "sparkling")
}

internal data class OnlineWine(
    val id: Int,
    val name: String,
    val winery: String,
    val region: String,
    val rating: String?,
    val reviews: String?,
    val imageUrl: String?
) {
    fun key(category: OnlineCategory) = "sampleapis:${category.endpoint}:$id"
}

internal data class WinePage(val wines: List<OnlineWine>, val hasMore: Boolean)

internal class WineHttpException(val status: Int) : IOException("HTTP $status")

internal object WineApi {
    const val PageSize = 12
    private val client = OkHttpClient.Builder()
        .callTimeout(30, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun page(category: OnlineCategory, number: Int, limit: Int = PageSize): WinePage =
        request("${category.endpoint}?_page=$number&_limit=$limit") { body, total ->
            val rows = JSONArray(body)
            val wines = List(rows.length()) { parseWine(rows.getJSONObject(it)) }
            val more = if (total != null) number * limit < total else rows.length() == limit
            WinePage(wines, more && wines.isNotEmpty())
        }

    suspend fun wine(category: OnlineCategory, id: Int): OnlineWine =
        request("${category.endpoint}/$id") { body, _ -> parseWine(JSONObject(body)) }

    private suspend fun <T> request(path: String, parse: (String, Int?) -> T): T =
        withContext(Dispatchers.IO) {
            val request = Request.Builder().url("https://api.sampleapis.com/wines/$path").build()
            client.newCall(request).execute().use { response ->
                if (response.code != 200) throw WineHttpException(response.code)
                val body = response.body?.string() ?: throw IOException("Missing response body")
                parse(body, response.header("X-Total-Count")?.toIntOrNull())
            }
        }

    private fun parseWine(row: JSONObject): OnlineWine {
        val rating = row.optJSONObject("rating")
        val winery = row.optString("winery").trim()
        val name = row.optString("wine").trim().ifBlank { winery }
        if (name.isBlank()) throw IOException("Missing wine name")
        return OnlineWine(
            id = row.getInt("id"),
            name = name,
            winery = winery,
            region = row.optString("location").replace(Regex("\\s+"), " ").trim(),
            rating = rating?.optString("average")?.takeIf { it.toDoubleOrNull() != null },
            reviews = rating?.optString("reviews")?.substringBefore(' ')?.takeIf { it.isNotBlank() },
            imageUrl = row.optString("image").takeIf {
                it.startsWith("https://images.vivino.com/thumbs/") && !it.endsWith(".svg")
            }
        )
    }
}
