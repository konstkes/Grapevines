package com.example.grapevines.ui.catalog

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.net.SocketTimeoutException

class CatalogRulesTest {
    private val wine = OnlineWine(7, "Rioja", "Bodega", "Spain", null, null, null)

    @Test
    fun duplicateIdsKeepFirstCardAndServerOrder() {
        val second = wine.copy(id = 2)
        val page = WinePage(listOf(wine, second, wine.copy(name = "Duplicate")), true)
        assertEquals(listOf(wine, second), CatalogState().received(1, page).wines)
    }

    @Test
    fun emptyContinuationStopsEvenWithMoreFlag() {
        val initial = CatalogState(wines = listOf(wine), nextPage = 2)
        val result = initial.received(2, WinePage(emptyList(), true))
        assertEquals(listOf(wine), result.wines)
        assertNull(result.nextPage)
    }

    @Test
    fun appendingAdvancesPageWithoutResettingGrid() {
        val before = CatalogState(listOf(wine), nextPage = 2, loadingPage = 2, revision = 5)
        val result = before.received(2, WinePage(listOf(wine.copy(id = 8)), true))
        assertEquals(3, result.nextPage)
        assertEquals(5, result.revision)
        assertFalse(result.loading)
    }

    @Test
    fun failedAppendKeepsRetryPageAndCacheAge() {
        val before = CatalogState(listOf(wine), nextPage = 3, loadingPage = 3, updatedAt = 123)
        val result = before.failed(3)
        assertFalse(result.loading)
        assertEquals(3, result.nextPage)
        assertEquals(3, result.failedPage)
        assertEquals(123L, result.updatedAt)
    }

    @Test
    fun emptyRefreshClearsObsoleteCards() {
        val before = CatalogState(listOf(wine), nextPage = 3, failedPage = 1)
        val result = before.received(1, WinePage(emptyList(), false))
        assertEquals(emptyList<OnlineWine>(), result.wines)
        assertNull(result.failedPage)
        assertNull(result.nextPage)
    }

    @Test
    fun timeoutBecomesLoadError() = runBlocking {
        assertNull(loadWineData<WinePage> { throw SocketTimeoutException() })
    }

    @Test
    fun cancellationIsNotConvertedToLoadError() {
        assertThrows(CancellationException::class.java) {
            runBlocking { loadWineData<WinePage> { throw CancellationException() } }
        }
    }

    @Test
    fun onlineKeysPreserveCategoryForSameId() {
        val keys = OnlineCategory.entries.map { wine.key(it) }
        assertEquals(
            setOf("sampleapis:reds:7", "sampleapis:whites:7", "sampleapis:rose:7", "sampleapis:sparkling:7"),
            keys.toSet()
        )
    }

    @Test
    fun sparklingDoesNotImplyColorAndNonVintageHasNoYear() {
        val details = wine.copy(name = "Brut N.V.", region = "France · Champagne")
            .asWine(OnlineCategory.SPARKLING)
        assertNull(details.category.color)
        assertNull(details.year)
        assertEquals("France", details.country)
    }
}
