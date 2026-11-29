package com.nhom.ngonnow

import android.app.Application
import com.google.firebase.FirebaseApp
import com.nhom.ngonnow.core.NetworkMonitor
import com.nhom.ngonnow.core.SecureStore
import com.nhom.ngonnow.data.local.AppDatabase
import com.nhom.ngonnow.data.remote.ApiClient
import com.nhom.ngonnow.data.remote.CatalogApi
import com.nhom.ngonnow.data.repo.AuthRepository
import com.nhom.ngonnow.data.repo.CatalogRepository
import com.nhom.ngonnow.data.remote.OrderApi
import com.nhom.ngonnow.data.repo.OrderRepository
import com.nhom.ngonnow.data.repo.ProfileRepository
import com.nhom.ngonnow.worker.OrderSyncScheduler

/**
 * Nơi tạo các đối tượng dùng chung (thay cho Hilt để project gọn).
 * Người 2 và Người 3: thêm repository của mình vào đây (xem ví dụ profileRepository).
 */
class NgonNowApp : Application() {
    val secureStore by lazy { SecureStore(this) }
    val database by lazy { AppDatabase.getInstance(this) }
    val networkMonitor by lazy { NetworkMonitor(this) }
    val api by lazy { ApiClient.create() }

    // NGƯỜI 1
    val profileRepository by lazy { ProfileRepository(database, api, networkMonitor) }
    val authRepository by lazy { AuthRepository(secureStore, networkMonitor, profileRepository) { firebaseReady } }

    // ---- NGƯỜI 2
    val catalogRepository by lazy {
        CatalogRepository(database, ApiClient.service(CatalogApi::class.java), networkMonitor)
    }

    // ---- NGƯỜI 3
    val orderRepository by lazy {
        OrderRepository(database, ApiClient.service(OrderApi::class.java), networkMonitor, secureStore.uidFlow)
    }

    override fun onCreate() {
        super.onCreate()
        OrderSyncScheduler.enqueue(this) // thử gửi lại đơn đang chờ mỗi lần mở app
    }


    /** false nếu chưa có app/google-services.json */
    val firebaseReady: Boolean get() = FirebaseApp.getApps(this).isNotEmpty()
}
