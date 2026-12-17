package com.example.grapevines

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.grapevines.ui.catalog.CatalogRepository
import com.example.grapevines.ui.catalog.OnlineCategory
import com.example.grapevines.ui.catalog.WineHttpException
import org.json.JSONException
import java.io.IOException
import java.util.concurrent.TimeUnit

class CatalogSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val repository = CatalogRepository(applicationContext)
        var retry = false
        var failed = false
        Log.i(Tag, "Starting sync, attempt=${runAttemptCount + 1}")
        for (category in OnlineCategory.entries) {
            try {
                val count = repository.sync(category)
                Log.i(Tag, "${category.endpoint}: saved $count wines")
            } catch (e: WineHttpException) {
                Log.w(Tag, "${category.endpoint}: HTTP ${e.status}")
                if (e.status == 408 || e.status == 429 || e.status >= 500) retry = true
                else failed = true
            } catch (e: IOException) {
                Log.w(Tag, "${category.endpoint}: ${e.javaClass.simpleName}")
                retry = true
            } catch (_: JSONException) {
                Log.w(Tag, "${category.endpoint}: invalid JSON")
                failed = true
            }
        }
        return when {
            retry && runAttemptCount < 3 -> Result.retry()
            retry || failed -> Result.failure()
            else -> Result.success()
        }.also { Log.i(Tag, "Sync result: $it") }
    }

    companion object {
        private const val Tag = "GrapeSync"
        private const val IntervalMinutes = 60L

        internal fun constraints() = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<CatalogSyncWorker>(IntervalMinutes, TimeUnit.MINUTES)
                .setInitialDelay(IntervalMinutes, TimeUnit.MINUTES)
                .setConstraints(constraints())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "catalog-sync", ExistingPeriodicWorkPolicy.KEEP, request
            )
        }
    }
}
