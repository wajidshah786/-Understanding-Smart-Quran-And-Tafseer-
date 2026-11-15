package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tells the app when the internet comes back, so screens that showed offline text (e.g. tafsir)
 * can load the full online version by themselves.
 */
object NetworkMonitor {
    private val _online = MutableStateFlow(true)
    val online: StateFlow<Boolean> = _online.asStateFlow()

    private val _reconnected = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    /** Emits once each time the device goes from no internet to internet. */
    val reconnected: SharedFlow<Unit> = _reconnected.asSharedFlow()

    @Volatile private var started = false

    fun init(context: Context) {
        if (started) return
        started = true
        val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        _online.value = try {
            cm.getNetworkCapabilities(cm.activeNetwork)
                ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        } catch (e: Exception) {
            SafeLog.ignored("NetworkMonitor", e); true
        }
        try {
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    val wasOnline = _online.value
                    _online.value = true
                    if (!wasOnline) _reconnected.tryEmit(Unit)
                }

                override fun onLost(network: Network) {
                    _online.value = false
                }
            })
        } catch (e: Exception) {
            SafeLog.ignored("NetworkMonitor", e)
        }
    }
}
