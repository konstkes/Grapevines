package com.example.grapevines

import android.graphics.BitmapFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.example.grapevines.ui.catalog.loadSamples
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DatasetTest {
    @Test
    fun localKeysAndPhotosMatchPackagedCatalog() = runBlocking {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        val wines = loadSamples(assets)
        assertEquals(227, wines.size)
        assertEquals(wines.size, wines.distinctBy { it.key }.size)
        wines.forEach { wine ->
            assertTrue(wine.key.matches(Regex("local:[a-f0-9]{12}")))
            assertEquals("file:///android_asset/images/${wine.id}.webp", wine.image)
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            assets.open("images/${wine.id}.webp").use { BitmapFactory.decodeStream(it, null, options) }
            assertTrue(wine.id, options.outWidth > 0 && options.outHeight > 0)
        }
    }
}
