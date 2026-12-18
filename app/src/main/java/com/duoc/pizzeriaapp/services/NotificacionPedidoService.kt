package com.duoc.pizzeriaapp.services

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import com.duoc.pizzeriaapp.intents.IntentsPedido
import com.duoc.pizzeriaapp.notifications.NotificadorPedido

// Servicio corto para notificaciones en primer plano: publica el aviso y
// termina con stopSelf. En segundo plano el coordinador usa WorkManager.
class NotificacionPedidoService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val idPedido = intent?.getIntExtra(IntentsPedido.EXTRA_PEDIDO_ID, ID_INVALIDO) ?: ID_INVALIDO
        if (idPedido == ID_INVALIDO) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        val estado = intent?.getStringExtra(NotificadorPedido.EXTRA_ESTADO) ?: "Actualizado"
        val cliente = intent?.getStringExtra(NotificadorPedido.EXTRA_CLIENTE) ?: "Cliente"
        NotificadorPedido.notificar(this, idPedido, estado, cliente)

        stopSelf(startId)
        return START_NOT_STICKY
    }

    companion object {
        private const val ID_INVALIDO = -1

        fun intentPara(
            contexto: Context,
            idPedido: Int,
            estado: String,
            cliente: String
        ): Intent =
            Intent(contexto, NotificacionPedidoService::class.java)
                .putExtra(IntentsPedido.EXTRA_PEDIDO_ID, idPedido)
                .putExtra(NotificadorPedido.EXTRA_ESTADO, estado)
                .putExtra(NotificadorPedido.EXTRA_CLIENTE, cliente)
    }
}
