package com.duoc.pizzeriaapp.repositorio

import com.duoc.pizzeriaapp.modelo.Cliente
import com.duoc.pizzeriaapp.modelo.ItemPedido
import com.duoc.pizzeriaapp.modelo.Pedido
import com.duoc.pizzeriaapp.servicio.DatosDemo
import com.duoc.pizzeriaapp.servicio.Pizzeria
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Implementación real sobre la instancia única de DatosDemo.
class PizzeriaPedidoRepositorio(
    private val pizzeria: Pizzeria = DatosDemo.instancia
) : PedidoRepositorio {

    private val _pedidos = MutableStateFlow(instantanea())
    override val pedidos: StateFlow<List<Pedido>> = _pedidos.asStateFlow()

    override fun registrar(cliente: Cliente, items: List<ItemPedido>, notas: String?): Pedido? {
        val pedido = pizzeria.registrarPedido(cliente, items, notas)
        if (pedido != null) {
            _pedidos.value = instantanea()
        }
        return pedido
    }

    override fun marcarEnviado(pedido: Pedido): Boolean {
        // La UI trabaja con copias del flujo: se resuelve la instancia canónica por id.
        val canonico = pizzeria.listarPedidos().firstOrNull { it.id == pedido.id } ?: return false
        val actualizado = pizzeria.marcarEnviado(canonico)
        if (actualizado) {
            _pedidos.value = instantanea()
        }
        return actualizado
    }

    override fun eliminar(pedido: Pedido): Boolean {
        val canonico = pizzeria.listarPedidos().firstOrNull { it.id == pedido.id } ?: return false
        val cancelado = pizzeria.cancelarPedido(canonico)
        if (cancelado) {
            _pedidos.value = instantanea()
        }
        return cancelado
    }

    // Copia cada pedido para que StateFlow detecte el cambio de estado: los
    // Pedido del dominio se mutan en el lugar y conservarían la misma identidad.
    private fun instantanea(): List<Pedido> = pizzeria.listarPedidos().map { pedido ->
        Pedido(
            id = pedido.id,
            cliente = pedido.cliente,
            itemsIniciales = pedido.items,
            notas = pedido.notas,
            estado = pedido.estado,
            repartidor = pedido.repartidor,
            fecha = pedido.fecha
        )
    }
}
