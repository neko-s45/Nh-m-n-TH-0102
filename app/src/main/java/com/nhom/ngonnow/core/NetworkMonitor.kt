package com.nhom.ngonnow.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

/** Theo dõi trạng thái mạng. Bật/tắt chế độ máy bay sẽ cập nhật ngay. */
class NetworkMonitor(context: Context) {
    private val cm = context.getSystemService(ConnectivityManager::class.java)
    private val _isOnline = MutableLiveData(isOnlineNow())
    val isOnline: LiveData<Boolean> = _isOnline

    init {
        cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { _isOnline.postValue(true) }
            override fun onLost(network: Network) { _isOnline.postValue(false) }
        })
    }

    fun isOnlineNow(): Boolean {
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
