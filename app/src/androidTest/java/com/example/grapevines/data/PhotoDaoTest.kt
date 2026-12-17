package com.example.grapevines.data

import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

internal class PhotoDaoTest : RoomTest<PhotoDatabase>(PhotoDatabase::class.java) {
    private val dao get() = db.photos()
    private val key = "local:7"

    private suspend fun add(path: String): WinePhotoRecord {
        val record = WinePhotoRecord(key, path)
        return record.copy(id = dao.add(record))
    }

    @Test
    fun galleryUsesInsertionOrderInsteadOfFileNames() = checkDao {
        val first = add("photos/z.jpg")
        val second = add("photos/a.jpg")
        assertTrue(first.id > 0 && second.id > first.id)
        assertEquals(listOf(first, second), dao.observe(key).first())
    }

    @Test
    fun galleryFiltersByFullWineKey() = checkDao {
        val local = add("photos/local.jpg")
        dao.add(WinePhotoRecord("sampleapis:reds:7", "photos/red.jpg"))
        assertEquals(listOf(local), dao.observe(key).first())
        assertEquals(emptyList<WinePhotoRecord>(), dao.observe("sampleapis:whites:7").first())
    }

    @Test
    fun removingMiddlePhotoKeepsRemainingOrder() = checkDao {
        val first = add("photos/1.jpg")
        val middle = add("photos/2.jpg")
        val last = add("photos/3.jpg")
        dao.remove(middle)
        assertEquals(listOf(first, last), dao.observe(key).first())
    }

    @Test
    fun staleDeleteDoesNotRemoveReaddedPhoto() = checkDao {
        val original = add("photos/same.jpg")
        dao.remove(original)
        assertEquals(emptyList<WinePhotoRecord>(), dao.observe(key).first())
        val replacement = add(original.relativePath)
        dao.remove(original)
        assertEquals(listOf(replacement), dao.observe(key).first())
    }
}
