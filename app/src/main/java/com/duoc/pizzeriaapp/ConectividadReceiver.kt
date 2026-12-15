package com.duoc.pizzeriaapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.widget.Toast

// Receiver de conectividad registrado dinámicamente por MainActivity.
// Desde API 24 los broadcasts implícitos del sistema no se entregan a
// receptores declarados en el Manifest: el IntentFilter se usa en runtime.
// CONNECTIVITY_ACTION y allNetworks están deprecados, pero se usan a
// propósito para evidenciar el BroadcastReceiver con IntentFilter.
@Suppress("DEPRECATION")
class ConectividadReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ConnectivityManager.CONNECTIVITY_ACTION) {
            return
        }
        if (!hayWifi(context)) {
            return
        }
        // Sincronización simulada: no hay backend real que consultar.
        Toast.makeText(
            context,
            "Wi-Fi conectado: pedidos sincronizados (simulado).",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun hayWifi(contexto: Context): Boolean {
        val gestor = contexto.getSystemService(ConnectivityManager::class.java) ?: return false
        // Se revisan todas las redes: con datos móviles activos, activeNetwork
        // puede seguir apuntando a la red celular justo tras conectar Wi-Fi.
        return gestor.allNetworks.any { redActiva ->
            val capacidades = gestor.getNetworkCapabilities(redActiva) ?: return@any false
            capacidades.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
                capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
    }
}
