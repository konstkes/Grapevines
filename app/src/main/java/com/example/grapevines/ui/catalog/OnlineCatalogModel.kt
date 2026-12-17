package com.example.grapevines.ui.catalog

import androidx.compose.runtime.mutableStateMapOf
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.json.JSONException
import java.io.IOException

internal data class CatalogState(
    val wines: List<OnlineWine> = emptyList(),
    val nextPage: Int? = 1,
    val loadingPage: Int? = null,
    val failedPage: Int? = null,
    val updatedAt: Long = 0,
    val revision: Int = 0
) {
    val loading get() = loadingPage != null

    fun failed(page: Int) = copy(loadingPage = null, failedPage = page)

    fun received(page: Int, result: WinePage): CatalogState {
        val previous = if (page == 1) emptyList() else wines
        val merged = (previous + result.wines).distinctBy { it.id }
        return CatalogState(
            wines = merged,
            nextPage = if (result.hasMore && merged.size > previous.size) page + 1 else null,
            revision = if (page == 1) revision + 1 else revision
        )
    }
}

internal suspend fun <T> loadWineData(load: suspend () -> T): T? = try {
    load()
} catch (_: IOException) {
    null
} catch (_: JSONException) {
    null
}

internal class OnlineCatalogModel(application: Application) : AndroidViewModel(application) {
    private val repository = CatalogRepository(application)
    private val categories = mutableStateMapOf<OnlineCategory, CatalogState>()

    init {
        OnlineCategory.entries.forEach { category ->
            viewModelScope.launch {
                repository.observe(category).collect { cached ->
                    val current = categories[category]
                    if (current == null || cached.updatedAt > current.updatedAt) {
                        categories[category] = cached.copy(
                            revision = current?.revision ?: 0,
                            loadingPage = current?.loadingPage
                        )
                    }
                }
            }
        }
    }

    fun state(category: OnlineCategory) = categories[category] ?: CatalogState(loadingPage = 1)

    fun load(category: OnlineCategory, page: Int) {
        val current = state(category)
        if (current.loading || (page != 1 && page != current.nextPage)) return
        categories[category] = current.copy(loadingPage = page, failedPage = null)
        viewModelScope.launch {
            val result = loadWineData { repository.load(category, page) }
            val latest = state(category)
            categories[category] = if (result == null) {
                latest.failed(page)
            } else {
                val data = if (latest.updatedAt > result.updatedAt) latest else result
                data.copy(loadingPage = null, revision = current.revision + if (page == 1) 1 else 0)
            }
        }
    }
}
