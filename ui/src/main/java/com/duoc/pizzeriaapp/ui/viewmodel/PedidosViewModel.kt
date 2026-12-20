package com.duoc.pizzeriaapp.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duoc.pizzeriaapp.modelo.EstadoPedido
import com.duoc.pizzeriaapp.modelo.Pedido
import com.duoc.pizzeriaapp.repositorio.PedidoRepositorio
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class FiltroPedidos(val etiqueta: String) {
    TODOS("Todos"),
    ACTIVOS("Activos"),
    ENVIADOS("Enviados"),
    CANCELADOS("Cancelados")
}

enum class OrdenPedidos(val etiqueta: String) {
    FECHA_DESC("Más recientes"),
    TOTAL_DESC("Mayor total")
}

// Criterio de filtrado de pedidos: estado combinado con rango de fechas inclusivo.
data class FiltroPedidosAvanzado(
    val estado: FiltroPedidos = FiltroPedidos.TODOS,
    val desde: LocalDate? = null,
    val hasta: LocalDate? = null
)

// Pedidos agrupados para la pantalla: activos, enviados y cancelados.
// El filtro y el orden se calculan una vez por emisión del repositorio.
class PedidosViewModel(
    private val pedidoRepositorio: PedidoRepositorio
) : ViewModel() {

    private val _pedidosActivos = MutableLiveData<List<Pedido>>(emptyList())
    val pedidosActivos: LiveData<List<Pedido>> = _pedidosActivos

    private val _pedidosEnviados = MutableLiveData<List<Pedido>>(emptyList())
    val pedidosEnviados: LiveData<List<Pedido>> = _pedidosEnviados

    private val _pedidosCancelados = MutableLiveData<List<Pedido>>(emptyList())
    val pedidosCancelados: LiveData<List<Pedido>> = _pedidosCancelados

    private val filtroState = MutableStateFlow(FiltroPedidos.TODOS)
    private val ordenState = MutableStateFlow(OrdenPedidos.FECHA_DESC)
    private val desdeState = MutableStateFlow<LocalDate?>(null)
    private val hastaState = MutableStateFlow<LocalDate?>(null)

    private val _filtroPedidos = MutableLiveData(FiltroPedidos.TODOS)
    val filtroPedidos: LiveData<FiltroPedidos> = _filtroPedidos

    private val _ordenPedidos = MutableLiveData(OrdenPedidos.FECHA_DESC)
    val ordenPedidos: LiveData<OrdenPedidos> = _ordenPedidos

    private val _desde = MutableLiveData<LocalDate?>(null)
    val desde: LiveData<LocalDate?> = _desde

    private val _hasta = MutableLiveData<LocalDate?>(null)
    val hasta: LiveData<LocalDate?> = _hasta

    // Mensaje de resultado de la accion de estado (exito o rechazo).
    private val _mensaje = MutableLiveData<String?>(null)
    val mensaje: LiveData<String?> = _mensaje

    private data class GruposPedidos(
        val activos: List<Pedido>,
        val enviados: List<Pedido>,
        val cancelados: List<Pedido>
    )

    init {
        viewModelScope.launch {
            combine(
                pedidoRepositorio.pedidos,
                filtroState,
                ordenState,
                desdeState,
                hastaState
            ) { pedidos, filtro, orden, desde, hasta ->
                agrupar(
                    pedidos = pedidos,
                    filtro = FiltroPedidosAvanzado(
                        estado = filtro,
                        desde = desde,
                        hasta = hasta
                    ),
                    orden = orden
                )
            }.collect { grupos -> publicarGrupos(grupos) }
        }
    }

    // Refleja la transición válida hacia ENVIADO definida en el dominio
    // (Pedido): solo desde EN_PREPARACION o EN_CAMINO; LISTO requiere pasar
    // antes por EN_CAMINO. La View solo consume este valor.
    fun puedeMarcarEnviado(pedido: Pedido): Boolean =
        pedido.estado == EstadoPedido.EN_PREPARACION ||
            pedido.estado == EstadoPedido.EN_CAMINO

    // La regla de cancelacion vive en Pedido; la View solo lee este booleano.
    fun puedeCancelar(pedido: Pedido): Boolean = pedido.puedeCancelarse()

    // Marca el pedido como enviado; el flujo del repositorio refresca la lista.
    fun marcarEnviado(pedido: Pedido) {
        if (pedidoRepositorio.marcarEnviado(pedido)) {
            _mensaje.value = "Pedido #${pedido.id} marcado como enviado."
        } else {
            _mensaje.value = "No se puede marcar como enviado el pedido #${pedido.id}."
        }
    }

    // Elimina logicamente el pedido (lo pasa a CANCELADO).
    fun cancelarPedido(pedido: Pedido) {
        if (pedidoRepositorio.eliminar(pedido)) {
            _mensaje.value = "Pedido #${pedido.id} cancelado."
        } else {
            _mensaje.value = "No se puede cancelar el pedido #${pedido.id}."
        }
    }

    fun cambiarFiltro(filtro: FiltroPedidos) {
        _filtroPedidos.value = filtro
        filtroState.value = filtro
    }

    fun cambiarOrden(orden: OrdenPedidos) {
        _ordenPedidos.value = orden
        ordenState.value = orden
    }

    // Extremo inferior inclusivo del rango; null desactiva el limite.
    fun cambiarDesde(fecha: LocalDate?) {
        _desde.value = fecha
        desdeState.value = fecha
    }

    // Extremo superior inclusivo del rango; null desactiva el limite.
    fun cambiarHasta(fecha: LocalDate?) {
        _hasta.value = fecha
        hastaState.value = fecha
    }

    fun limpiarFiltroFechas() {
        _desde.value = null
        _hasta.value = null
        desdeState.value = null
        hastaState.value = null
    }

    // Limpia el mensaje de la visita anterior; los datos llegan por el flujo.
    fun alEntrar() {
        _mensaje.value = null
    }

    private fun publicarGrupos(grupos: GruposPedidos) {
        _pedidosActivos.value = grupos.activos
        _pedidosEnviados.value = grupos.enviados
        _pedidosCancelados.value = grupos.cancelados
    }

    private fun agrupar(
        pedidos: List<Pedido>,
        filtro: FiltroPedidosAvanzado,
        orden: OrdenPedidos
    ): GruposPedidos {
        val activos: MutableList<Pedido> = mutableListOf()
        val enviados: MutableList<Pedido> = mutableListOf()
        val cancelados: MutableList<Pedido> = mutableListOf()

        for (pedido in ordenar(pedidos, orden)) {
            val coincideEstado: Boolean = when (filtro.estado) {
                FiltroPedidos.TODOS -> true
                FiltroPedidos.ACTIVOS ->
                    pedido.estado != EstadoPedido.ENVIADO &&
                        pedido.estado != EstadoPedido.CANCELADO
                FiltroPedidos.ENVIADOS -> pedido.estado == EstadoPedido.ENVIADO
                FiltroPedidos.CANCELADOS -> pedido.estado == EstadoPedido.CANCELADO
            }
            val visible: Boolean = coincideEstado &&
                estaEnRango(pedido.fecha, filtro.desde, filtro.hasta)
            if (!visible) {
                continue
            }

            when (pedido.estado) {
                EstadoPedido.CANCELADO -> cancelados.add(pedido)
                EstadoPedido.ENVIADO -> enviados.add(pedido)
                else -> activos.add(pedido)
            }
        }

        return GruposPedidos(activos, enviados, cancelados)
    }

    // Rango inclusivo: sin extremos equivale a no filtrar por fecha.
    private fun estaEnRango(fecha: LocalDate, desde: LocalDate?, hasta: LocalDate?): Boolean {
        val cumpleDesde = desde == null || !fecha.isBefore(desde)
        val cumpleHasta = hasta == null || !fecha.isAfter(hasta)
        return cumpleDesde && cumpleHasta
    }

    private fun ordenar(pedidos: List<Pedido>, orden: OrdenPedidos): List<Pedido> {
        return when (orden) {
            // Orden estable: los empates conservan el orden de la fuente.
            OrdenPedidos.FECHA_DESC ->
                pedidos.sortedWith(compareByDescending<Pedido> { it.fecha })
            OrdenPedidos.TOTAL_DESC -> pedidos
                .map { pedido -> pedido to pedido.calcularTotal() }
                .sortedWith(compareByDescending<Pair<Pedido, Double>> { it.second })
                .map { it.first }
        }
    }
}
