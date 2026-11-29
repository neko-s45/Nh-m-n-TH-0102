package com.nhom.ngonnow.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

object OrderSyncScheduler {
    fun enqueue(context: Context) {
        val request = OneTimeWorkRequestBuilder<OrderSyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork("ngonnow-order-sync", ExistingWorkPolicy.KEEP, request)
    }
}
