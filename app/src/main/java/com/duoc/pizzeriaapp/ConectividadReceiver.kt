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
        val redActiva = gestor.activeNetwork ?: return false
        val capacidades = gestor.getNetworkCapabilities(redActiva) ?: return false
        return capacidades.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }
}
