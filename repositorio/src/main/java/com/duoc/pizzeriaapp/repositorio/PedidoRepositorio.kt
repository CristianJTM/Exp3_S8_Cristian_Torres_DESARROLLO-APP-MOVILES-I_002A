package com.duoc.pizzeriaapp.repositorio

import com.duoc.pizzeriaapp.modelo.Cliente
import com.duoc.pizzeriaapp.modelo.ItemPedido
import com.duoc.pizzeriaapp.modelo.Pedido
import kotlinx.coroutines.flow.StateFlow

// Contrato de acceso a pedidos. Publica la lista como estado observable:
// cada alta o cambio de estado emite una nueva lista a los ViewModels.
interface PedidoRepositorio {

    val pedidos: StateFlow<List<Pedido>>

    // Devuelve null cuando el pedido no se pudo registrar (inventario insuficiente).
    fun registrar(cliente: Cliente, items: List<ItemPedido>, notas: String?): Pedido?

    // Devuelve false cuando la transición de estado no es válida.
    fun marcarEnviado(pedido: Pedido): Boolean

    // Cancela lógicamente el pedido (pasa a CANCELADO); false si no es válido.
    fun eliminar(pedido: Pedido): Boolean

    // Lectura por id sobre la instantánea publicada. La implementación por
    // defecto evita duplicar la búsqueda en los fakes de prueba.
    fun obtenerPorId(id: Int): Pedido? = pedidos.value.firstOrNull { it.id == id }
}
