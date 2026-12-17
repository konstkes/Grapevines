package com.example.grapevines.data

import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before

internal abstract class RoomTest<T : RoomDatabase>(private val type: Class<T>) {
    protected lateinit var db: T

    @Before
    fun openDatabase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, type).build()
    }

    @After
    fun closeDatabase() = db.close()

    protected fun checkDao(block: suspend () -> Unit) = runBlocking {
        withTimeout(10_000) { block() }
    }
}
