package com.duoc.pizzeriaapp

import android.app.Application
import com.duoc.pizzeriaapp.notifications.NotificacionPedidoCoordinador
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

// Application: mantiene el coordinador de notificaciones con alcance de
// proceso, independiente del ciclo de vida de las Activities.
class PizzeriaApp : Application() {

    private val alcanceAplicacion = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val notificaciones: NotificacionPedidoCoordinador by lazy {
        NotificacionPedidoCoordinador(
            contexto = applicationContext,
            scope = alcanceAplicacion
        )
    }

    override fun onCreate() {
        super.onCreate()
        notificaciones.iniciar()
    }
}
