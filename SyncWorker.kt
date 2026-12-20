package com.devicegateway.app

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker.Result
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

// Queue ke SMS server par bhejta hai. Net nahi ho ya device pending ho to wait karta hai.
class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val p = Prefs(applicationContext)
        if (p.serverUrl.isBlank() || !p.registered) return Result.success()

        for (item in p.queue()) {
            val j = JSONObject(item)
            try {
                Api.forwardSms(p, j.optString("from"), j.optString("body"))
                p.dequeue(item)
                p.log("SMS server par bheja: ${j.optString("from")}")
            } catch (e: HttpError) {
                // 401/403 = device abhi approve nahi hua ya block hai, queue me rehne do
                if (e.code == 401 || e.code == 403) return Result.success()
                return Result.retry()
            } catch (e: IOException) {
                return Result.retry()
            }
        }
        return Result.success()
    }

    companion object {
        fun enqueue(ctx: Context) {
            val req = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(ctx)
                .enqueueUniqueWork("dg-sync", ExistingWorkPolicy.APPEND_OR_REPLACE, req)
        }
    }
}
