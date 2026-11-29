package com.nhom.ngonnow.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nhom.ngonnow.NgonNowApp

/** NGƯỜI 3: gửi lại các đơn PENDING_SYNC khi có mạng. */
class OrderSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        val app = applicationContext as NgonNowApp
        if (app.orderRepository.syncPendingOrders()) Result.success() else Result.retry()
    } catch (e: Exception) {
        Result.retry()
    }
}
