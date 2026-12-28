package app.aresbot.sms.ui

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import app.aresbot.sms.forward.Link

fun isOnline(context: Context): Boolean {
    val manager = context.getSystemService(ConnectivityManager::class.java)
    return manager.getNetworkCapabilities(manager.activeNetwork)
        ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}

/** Calls [onChange] on the main thread when the link or the network changes. Returns how to stop. */
fun watchHome(context: Context, link: Link, onChange: () -> Unit): () -> Unit {
    val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> onChange() }
    link.preferences.registerOnSharedPreferenceChangeListener(listener)

    val manager = context.getSystemService(ConnectivityManager::class.java)
    val network = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = onChange()

        override fun onLost(network: Network) = onChange()
    }
    manager.registerDefaultNetworkCallback(network, Handler(Looper.getMainLooper()))

    return {
        link.preferences.unregisterOnSharedPreferenceChangeListener(listener)
        manager.unregisterNetworkCallback(network)
    }
}
