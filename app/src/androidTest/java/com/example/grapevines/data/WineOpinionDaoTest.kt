package com.example.grapevines.data

import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

internal class WineOpinionDaoTest : RoomTest<WineDatabase>(WineDatabase::class.java) {
    private val dao get() = db.opinions()
    private val liked = WineOpinion("sampleapis:reds:7", true)

    @Test
    fun removingBookmarkPreservesRatingUntilCleared() = checkDao {
        dao.rate(liked.wineKey, 1)
        dao.toggleFavorite(liked.wineKey, null)
        assertEquals(liked.copy(score = 1), dao.get(liked.wineKey))
        dao.toggleFavorite(liked.wineKey, null)
        assertEquals(liked.copy(favorite = false, score = 1), dao.get(liked.wineKey))
        dao.rate(liked.wineKey, null)
        assertNull(dao.get(liked.wineKey))
    }

    @Test
    fun ratingDoesNotChangeBookmarkOrPublicScore() = checkDao {
        val snapshot = WineSnapshot("Barolo", "Vietti", "Italy", "2019", null, "4.8", "92")
        dao.toggleFavorite(liked.wineKey, snapshot)
        dao.rate(liked.wineKey, 2)
        dao.rate(liked.wineKey, 5)
        assertEquals(listOf(liked.copy(score = 5, snapshot = snapshot)), dao.observeAll().first())
        dao.rate(liked.wineKey, null)
        assertEquals(liked.copy(snapshot = snapshot), dao.get(liked.wineKey))
        dao.toggleFavorite(liked.wineKey, null)
        dao.attachSnapshot(liked.wineKey, snapshot)
        assertNull(dao.get(liked.wineKey))
    }

    @Test
    fun invalidScoresAreRejected() {
        for (invalid in listOf(0, 6)) {
            assertThrows(IllegalArgumentException::class.java) { liked.copy(score = invalid) }
        }
    }

    @Test
    fun clearingOneWinePreservesOtherSourcesAndCategories() = checkDao {
        val local = WineOpinion("local:7", true)
        val white = WineOpinion("sampleapis:whites:7", score = 3)
        dao.save(local)
        dao.save(white)
        dao.save(liked)
        dao.clear(liked.wineKey)
        assertEquals(setOf(local, white), dao.observeAll().first().toSet())
    }

    @Test
    fun clearingMissingKeyKeepsSavedOpinion() = checkDao {
        dao.save(liked)
        dao.clear("local:99")
        assertEquals(listOf(liked), dao.observeAll().first())
    }
}
