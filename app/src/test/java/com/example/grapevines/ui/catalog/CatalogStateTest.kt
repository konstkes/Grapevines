package com.example.grapevines.ui.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CatalogStateTest {
    private fun page(vararg ids: Int, more: Boolean = true) = WinePage(
        ids.map { OnlineWine(it, "Wine $it", "Winery", "Region", null, null, null) },
        hasMore = more
    )

    @Test
    fun emptyFirstPageStopsPagination() {
        val state = CatalogState().received(1, page(more = false))
        assertEquals(emptyList<OnlineWine>(), state.wines)
        assertNull(state.nextPage)
    }

    @Test
    fun retryKeepsCardsAndMergesOverlappingPages() {
        val initial = CatalogState().received(1, page(1, 2))
        val failed = initial.failed(2)
        assertEquals(initial.wines, failed.wines)
        assertEquals(2, failed.failedPage)
        val result = failed.received(2, page(2, 3, more = false))
        assertEquals(listOf(1, 2, 3), result.wines.map { it.id })
        assertNull(result.failedPage)
        assertNull(result.nextPage)
    }

    @Test
    fun repeatedPageDoesNotCauseEndlessLoading() {
        val initial = CatalogState().received(1, page(1, 2))
        assertNull(initial.received(2, page(1, 2)).nextPage)
    }

    @Test
    fun refreshReplacesPagesOnlyAfterSuccess() {
        val before = CatalogState().received(1, page(1)).received(2, page(2))
        val failed = before.failed(1)
        assertEquals(before.wines, failed.wines)
        assertEquals(1, failed.failedPage)
        val refreshed = failed.received(1, page(3))
        assertEquals(listOf(3), refreshed.wines.map { it.id })
        assertEquals(2, refreshed.nextPage)
        assertEquals(before.revision + 1, refreshed.revision)
    }
}
