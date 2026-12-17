package com.example.grapevines.data

import android.database.sqlite.SQLiteConstraintException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

internal class CatalogDaoTest : RoomTest<CatalogDatabase>(CatalogDatabase::class.java) {
    private val dao get() = db.catalog()
    private val section = CatalogSection("reds", 1, 2, 100)
    private val red = CachedWine("reds", 7, 0, "Rioja", "Bodega", "España", null, null, null)
    private val white = red.copy(category = "whites", name = "Chablis")

    @Test
    fun missingSectionHasNoSnapshot() = checkDao {
        assertNull(dao.observe("reds").first())
    }

    @Test
    fun sameIdReturnsCorrectCategory() = checkDao {
        dao.replace(section, listOf(red))
        dao.replace(section.copy(category = "whites"), listOf(white))
        assertEquals(red, dao.wine("reds", 7))
        assertEquals(white, dao.wine("whites", 7))
        assertNull(dao.wine("rose", 7))
    }

    @Test
    fun replacementRemovesStaleRowsAndUpdatesDetails() = checkDao {
        dao.replace(section, listOf(red, red.copy(id = 8, position = 1)))
        val edited = red.copy(rating = "4.8", reviews = "21", imageUrl = "https://example.org/7.jpg")
        dao.replace(section.copy(updatedAt = 200), listOf(edited))
        assertNull(dao.wine("reds", 8))
        assertEquals(edited, dao.wine("reds", 7))
    }

    @Test
    fun emptyRefreshOnlyClearsTargetSection() = checkDao {
        dao.replace(section, listOf(red))
        dao.replace(section.copy(category = "whites"), listOf(white))
        val empty = section.copy(nextPage = null, updatedAt = 200)
        dao.replace(empty, emptyList())
        assertEquals(CatalogSnapshot(empty, emptyList()), dao.observe("reds").first())
        assertEquals(white, dao.wine("whites", 7))
    }

    @Test
    fun conflictingInsertRollsBackWholeReplacement() = checkDao {
        dao.replace(section, listOf(red))
        val duplicate = red.copy(id = 9)
        try {
            dao.replace(section.copy(pages = 2, nextPage = 3), listOf(duplicate, duplicate))
            fail("Duplicate primary key was accepted")
        } catch (_: SQLiteConstraintException) {
            assertEquals(CatalogSnapshot(section, listOf(red)), dao.observe("reds").first())
        }
    }

    @Test
    fun activeObserverGetsCompleteUpdatedSnapshot() = checkDao {
        dao.replace(section, listOf(red))
        val last = section.copy(pages = 2, nextPage = null, updatedAt = 200)
        val replacement = red.copy(id = 12)
        val snapshots = dao.observe("reds").onEach {
            if (it?.section == section) dao.replace(last, listOf(replacement))
        }.take(2).toList()
        assertEquals(CatalogSnapshot(section, listOf(red)), snapshots.first())
        assertEquals(CatalogSnapshot(last, listOf(replacement)), snapshots.last())
    }
}
