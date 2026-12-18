package com.duoc.pizzeriaapp.connectivity

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper

// Monitorea la red predeterminada con NetworkCallback (API 24+) y avisa
// solo en la transición de "sin Wi-Fi" a "Wi-Fi con Internet".
class ConectividadMonitor(
    contexto: Context,
    private val alConectarWifi: () -> Unit
) {

    private val gestor = contexto.applicationContext.getSystemService(ConnectivityManager::class.java)
    private val manejador = Handler(Looper.getMainLooper())
    private var callback: ConnectivityManager.NetworkCallback? = null
    private var redActual: Network? = null
    private var conectadoAWifi = false

    fun iniciar() {
        val gestorActual = gestor ?: return
        if (callback != null) {
            return
        }
        redActual = gestorActual.activeNetwork
        conectadoAWifi = esWifi(gestorActual.getNetworkCapabilities(redActual))

        val nuevo = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                enPrincipal {
                    redActual = network
                }
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                val esWifiAhora = esWifi(caps)
                enPrincipal {
                    redActual = network
                    actualizar(esWifiAhora)
                }
            }

            override fun onLost(network: Network) {
                enPrincipal {
                    if (redActual == network) {
                        redActual = null
                        actualizar(false)
                    }
                }
            }
        }
        callback = nuevo
        gestorActual.registerDefaultNetworkCallback(nuevo)
    }

    fun detener() {
        val actual = callback ?: return
        callback = null
        redActual = null
        conectadoAWifi = false
        gestor?.unregisterNetworkCallback(actual)
    }

    private fun enPrincipal(accion: () -> Unit) {
        manejador.post {
            if (callback != null) {
                accion()
            }
        }
    }

    private fun actualizar(ahoraConectado: Boolean) {
        val antes = conectadoAWifi
        conectadoAWifi = ahoraConectado
        if (!antes && ahoraConectado) {
            alConectarWifi()
        }
    }

    private fun esWifi(caps: NetworkCapabilities?): Boolean =
        caps != null &&
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
