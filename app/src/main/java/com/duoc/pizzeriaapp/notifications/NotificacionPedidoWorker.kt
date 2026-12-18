package com.duoc.pizzeriaapp.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.duoc.pizzeriaapp.intents.IntentsPedido

// Trabajo diferido para publicar la notificación cuando la app no está visible.
// WorkManager persiste la solicitud y evita las restricciones de inicio de
// Services en segundo plano (Android 8+ / 12+).
class NotificacionPedidoWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val idPedido = inputData.getInt(IntentsPedido.EXTRA_PEDIDO_ID, ID_INVALIDO)
        if (idPedido == ID_INVALIDO) {
            return Result.failure()
        }
        val estado = inputData.getString(NotificadorPedido.EXTRA_ESTADO) ?: "Actualizado"
        val cliente = inputData.getString(NotificadorPedido.EXTRA_CLIENTE) ?: "Cliente"
        NotificadorPedido.notificar(applicationContext, idPedido, estado, cliente)
        return Result.success()
    }

    companion object {
        private const val ID_INVALIDO = -1

        fun solicitud(idPedido: Int, estado: String, cliente: String): OneTimeWorkRequest {
            val datos = workDataOf(
                IntentsPedido.EXTRA_PEDIDO_ID to idPedido,
                NotificadorPedido.EXTRA_ESTADO to estado,
                NotificadorPedido.EXTRA_CLIENTE to cliente
            )
            return OneTimeWorkRequestBuilder<NotificacionPedidoWorker>()
                .setInputData(datos)
                .build()
        }
    }
}
