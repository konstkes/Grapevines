package com.example.grapevines

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

/** Opt-in ADB probe: enqueue the real worker, then leave time to background or close the UI. */
@RunWith(AndroidJUnit4::class)
class CatalogSyncProbe {
    @Test
    fun enqueueForDeviceCheck() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("catalogProbe") == "true")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = WorkManager.getInstance(context)
        val work = OneTimeWorkRequestBuilder<CatalogSyncWorker>()
            .setConstraints(CatalogSyncWorker.constraints())
            .setInitialDelay(30, TimeUnit.SECONDS)
            .addTag("catalog-probe")
            .build()
        manager.enqueue(work).result.get(10, TimeUnit.SECONDS)
        assertEquals(WorkInfo.State.ENQUEUED, manager.getWorkInfoById(work.id).get()?.state)
    }
}
