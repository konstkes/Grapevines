package com.example.grapevines.ui.catalog

import android.content.Context
import com.example.grapevines.data.CachedWine
import com.example.grapevines.data.CatalogDatabase
import com.example.grapevines.data.CatalogSection
import com.example.grapevines.data.CatalogSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class CatalogRepository(context: Context) {
    private val dao = CatalogDatabase.get(context).catalog()

    // Both the worker and the UI update the same pages in the application process.
    private companion object {
        val locks = OnlineCategory.entries.associateWith { Mutex() }
    }

    fun observe(category: OnlineCategory) = dao.observe(category.endpoint)
        .distinctUntilChanged()
        .map { it?.toState() ?: CatalogState() }
        .flowOn(Dispatchers.Default)

    suspend fun wine(category: OnlineCategory, id: Int): OnlineWine =
        dao.wine(category.endpoint, id)?.toWine() ?: WineApi.wine(category, id)

    suspend fun load(category: OnlineCategory, page: Int): CatalogState =
        locks.getValue(category).withLock {
            val cached = observe(category).first()
            if (page > 1 && cached.nextPage != page) return@withLock cached
            val result = WineApi.page(category, page)
            val updated = cached.received(page, result)
            store(category, page, updated)
        }

    suspend fun sync(category: OnlineCategory): Int = locks.getValue(category).withLock {
        val pages = dao.section(category.endpoint)?.pages ?: 1
        val result = WineApi.page(category, number = 1, limit = pages * WineApi.PageSize)
        val updated = CatalogState().received(1, result)
        val loaded = if (result.hasMore) pages else
            maxOf(1, (result.wines.size + WineApi.PageSize - 1) / WineApi.PageSize)
        store(category, loaded, updated.copy(nextPage = if (result.hasMore) loaded + 1 else null))
        updated.wines.size
    }

    private suspend fun store(category: OnlineCategory, pages: Int, state: CatalogState): CatalogState {
        val section = CatalogSection(category.endpoint, pages, state.nextPage, System.currentTimeMillis())
        val rows = state.wines.mapIndexed { index, wine ->
            CachedWine(
                category.endpoint, wine.id, index, wine.name, wine.winery, wine.region,
                wine.rating, wine.reviews, wine.imageUrl
            )
        }
        dao.replace(section, rows)
        return state.copy(updatedAt = section.updatedAt)
    }
}

private fun CatalogSnapshot.toState() = CatalogState(
    wines = wines.sortedBy { it.position }.map { it.toWine() },
    nextPage = section.nextPage,
    updatedAt = section.updatedAt
)

private fun CachedWine.toWine() = OnlineWine(id, name, winery, region, rating, reviews, imageUrl)
