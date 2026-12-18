package com.duoc.pizzeriaapp.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.duoc.pizzeriaapp.R
import com.duoc.pizzeriaapp.intents.IntentsPedido

// Construcción y publicación de la notificación local de seguimiento.
// La comparten el Service (primer plano) y el Worker (segundo plano).
object NotificadorPedido {

    private const val CANAL_ID = "seguimiento_pedidos"

    const val EXTRA_ESTADO = "extra_estado"
    const val EXTRA_CLIENTE = "extra_cliente"

    fun asegurarCanal(contexto: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CANAL_ID,
                "Seguimiento de pedidos",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Avisos cuando un pedido sale a reparto o se envía."
            }
            contexto.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
        }
    }

    fun tienePermiso(contexto: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true
        }
        return ContextCompat.checkSelfPermission(
            contexto,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun notificar(contexto: Context, idPedido: Int, estado: String, cliente: String) {
        asegurarCanal(contexto)
        if (!tienePermiso(contexto)) {
            return
        }

        val abrirSeguimiento = PendingIntent.getActivity(
            contexto,
            idPedido,
            IntentsPedido.seguimiento(contexto, idPedido),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificacion = NotificationCompat.Builder(contexto, CANAL_ID)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle("Pedido #$idPedido: $estado")
            .setContentText("Cliente: $cliente")
            .setContentIntent(abrirSeguimiento)
            .setAutoCancel(true)
            .build()

        // El permiso se comprobó justo antes de llamar a notify.
        @Suppress("MissingPermission")
        NotificationManagerCompat.from(contexto).notify(idPedido, notificacion)
    }
}
