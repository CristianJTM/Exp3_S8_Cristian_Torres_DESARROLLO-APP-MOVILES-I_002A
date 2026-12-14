package com.duoc.pizzeriaapp

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

// Servicio corto: publica la notificación de seguimiento y termina con
// stopSelf. Se arranca solo mientras la app está visible (el observador vive
// en MainActivity con STARTED), por lo que basta startService.
class NotificacionPedidoService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val idPedido = intent?.getIntExtra(EXTRA_PEDIDO_ID, ID_INVALIDO) ?: ID_INVALIDO
        if (idPedido == ID_INVALIDO) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        val estado = intent?.getStringExtra(EXTRA_ESTADO) ?: "Actualizado"
        val cliente = intent?.getStringExtra(EXTRA_CLIENTE) ?: "Cliente"

        crearCanal()
        // Sin permiso en API 33+ la notificación se descarta en silencio:
        // se comprueba antes para no intentar publicarla.
        if (tienePermisoNotificaciones()) {
            publicar(idPedido, estado, cliente)
        }
        stopSelf(startId)
        return START_NOT_STICKY
    }

    private fun crearCanal() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CANAL_ID,
                "Seguimiento de pedidos",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Avisos cuando un pedido sale a reparto o se envía."
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
        }
    }

    private fun publicar(idPedido: Int, estado: String, cliente: String) {
        val abrirSeguimiento = PendingIntent.getActivity(
            this,
            idPedido,
            IntentsPedido.seguimiento(this, idPedido),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificacion: Notification = NotificationCompat.Builder(this, CANAL_ID)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle("Pedido #$idPedido: $estado")
            .setContentText("Cliente: $cliente")
            .setContentIntent(abrirSeguimiento)
            .setAutoCancel(true)
            .build()

        // El permiso se comprobó justo antes de llamar a notify.
        @Suppress("MissingPermission")
        NotificationManagerCompat.from(this).notify(idPedido, notificacion)
    }

    private fun tienePermisoNotificaciones(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true
        }
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    companion object {
        private const val ID_INVALIDO = -1
        private const val CANAL_ID = "seguimiento_pedidos"

        const val EXTRA_PEDIDO_ID = "extra_pedido_id"
        const val EXTRA_ESTADO = "extra_estado"
        const val EXTRA_CLIENTE = "extra_cliente"

        fun intentPara(
            contexto: Context,
            idPedido: Int,
            estado: String,
            cliente: String
        ): Intent =
            Intent(contexto, NotificacionPedidoService::class.java)
                .putExtra(EXTRA_PEDIDO_ID, idPedido)
                .putExtra(EXTRA_ESTADO, estado)
                .putExtra(EXTRA_CLIENTE, cliente)
    }
}
