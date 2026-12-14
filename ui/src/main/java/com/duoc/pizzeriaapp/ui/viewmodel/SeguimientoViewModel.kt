package com.duoc.pizzeriaapp.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duoc.pizzeriaapp.modelo.Pedido
import com.duoc.pizzeriaapp.repositorio.PedidoRepositorio
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

// Seguimiento de un pedido concreto: publica la versión más reciente del flujo
// del repositorio, identificada por id (no por posición).
class SeguimientoViewModel(
    pedidoRepositorio: PedidoRepositorio,
    private val pedidoId: Int
) : ViewModel() {

    private val _pedido = MutableLiveData<Pedido?>(pedidoRepositorio.obtenerPorId(pedidoId))
    val pedido: LiveData<Pedido?> = _pedido

    init {
        // Se recalcula desde el flujo para reflejar cambios de estado en vivo.
        viewModelScope.launch {
            pedidoRepositorio.pedidos.collect {
                _pedido.value = pedidoRepositorio.obtenerPorId(pedidoId)
            }
        }
    }
}
