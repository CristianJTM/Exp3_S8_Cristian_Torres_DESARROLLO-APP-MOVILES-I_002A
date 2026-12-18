package com.duoc.pizzeriaapp.notifications

import android.content.Context
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.work.WorkManager
import com.duoc.pizzeriaapp.modelo.EstadoPedido
import com.duoc.pizzeriaapp.modelo.Pedido
import com.duoc.pizzeriaapp.repositorio.PedidoRepositorio
import com.duoc.pizzeriaapp.repositorio.RepositorioProvider
import com.duoc.pizzeriaapp.services.NotificacionPedidoService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

// Coordinador de aplicación: observa el repositorio aunque la Activity no esté
// visible. Si la app está en primer plano usa el Service; si está en segundo
// plano encola un Worker en WorkManager.
class NotificacionPedidoCoordinador(
    private val contexto: Context,
    private val scope: CoroutineScope,
    private val repositorio: PedidoRepositorio = RepositorioProvider.pedidos,
    private val tienePermiso: () -> Boolean = { NotificadorPedido.tienePermiso(contexto) },
    private val estaEnPrimerPlano: () -> Boolean = {
        ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
    },
    private val notificarEnPrimerPlano: (Pedido) -> Unit = { pedido ->
        contexto.startService(NotificacionPedidoService.intentPara(
            contexto = contexto,
            idPedido = pedido.id,
            estado = pedido.estado.descripcion,
            cliente = pedido.cliente.nombre
        ))
    },
    private val programarEnSegundoPlano: (Pedido) -> Unit = { pedido ->
        val solicitud = NotificacionPedidoWorker.solicitud(
            idPedido = pedido.id,
            estado = pedido.estado.descripcion,
            cliente = pedido.cliente.nombre
        )
        WorkManager.getInstance(contexto).enqueue(solicitud)
    }
) {

    private val estadosPrevios = mutableMapOf<Int, EstadoPedido>()

    private val _permisoPendiente = MutableStateFlow<Pedido?>(null)
    val permisoPendiente: StateFlow<Pedido?> = _permisoPendiente.asStateFlow()

    private var trabajo: Job? = null

    fun iniciar() {
        if (trabajo?.isActive == true) {
            return
        }
        trabajo = scope.launch {
            repositorio.pedidos.collect { pedidos ->
                for (pedido in pedidos) {
                    val estadoAnterior = estadosPrevios[pedido.id]
                    estadosPrevios[pedido.id] = pedido.estado
                    if (requiereNotificacion(estadoAnterior, pedido.estado)) {
                        atenderCambio(pedido)
                    }
                }
            }
        }
    }

    fun detener() {
        trabajo?.cancel()
        trabajo = null
        estadosPrevios.clear()
    }

    // MainActivity pide el permiso cuando hay un aviso pendiente y notifica
    // el resultado para continuar con la publicación.
    fun resolverPermiso(pedido: Pedido, concedido: Boolean) {
        if (_permisoPendiente.value?.id == pedido.id) {
            _permisoPendiente.value = null
        }
        if (concedido) {
            notificar(pedido)
        }
    }

    private fun atenderCambio(pedido: Pedido) {
        if (tienePermiso()) {
            notificar(pedido)
        } else {
            _permisoPendiente.value = pedido
        }
    }

    private fun notificar(pedido: Pedido) {
        if (estaEnPrimerPlano()) {
            try {
                notificarEnPrimerPlano(pedido)
            } catch (e: IllegalStateException) {
                // Si el estado cambió justo al pasar a segundo plano, se difiere.
                programarEnSegundoPlano(pedido)
            }
        } else {
            programarEnSegundoPlano(pedido)
        }
    }
}
