package com.example.apipm.data.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

// Informa si el dispositivo tiene conexión a internet.
class ObservadorConectividad(contexto: Context) {

    private val manager =
        contexto.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    fun hayConexion(): Boolean {
        val red = manager.activeNetwork ?: return false
        val capacidades = manager.getNetworkCapabilities(red) ?: return false
        return capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    // Emite true/false cada vez que cambia la conexión.
    val conexion: Flow<Boolean> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(true)
            }

            override fun onLost(network: Network) {
                trySend(hayConexion())
            }
        }
        manager.registerDefaultNetworkCallback(callback)
        trySend(hayConexion())
        awaitClose { manager.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged()
}