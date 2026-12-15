package com.duoc.pizzeriaapp.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.duoc.pizzeriaapp.modelo.Bebida
import com.duoc.pizzeriaapp.modelo.Cliente
import com.duoc.pizzeriaapp.modelo.EstadoPedido
import com.duoc.pizzeriaapp.modelo.ItemPedido
import com.duoc.pizzeriaapp.modelo.Pedido
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SeguimientoViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun pedido(id: Int, estado: EstadoPedido = EstadoPedido.EN_PREPARACION): Pedido =
        Pedido(
            id = id,
            cliente = Cliente("Cliente$id", "+56 9 5555 1111", "c$id@demo.com", "Centro"),
            itemsIniciales = listOf(ItemPedido(Bebida("Cola", 1000.0), 1)),
            estado = estado
        )

    @Test
    fun `muestra el pedido existente por id`() {
        val repositorio = PedidoRepositorioFake(listOf(pedido(7), pedido(8)))
        val viewModel = SeguimientoViewModel(repositorio, 7)

        assertEquals(7, viewModel.pedido.value?.id)
        assertEquals(EstadoPedido.EN_PREPARACION, viewModel.pedido.value?.estado)
    }

    @Test
    fun `pedido inexistente publica null`() {
        val repositorio = PedidoRepositorioFake(listOf(pedido(7)))
        val viewModel = SeguimientoViewModel(repositorio, 99)

        assertNull(viewModel.pedido.value)
    }

    @Test
    fun `actualiza el LiveData cuando el repositorio emite un cambio de estado`() {
        val original = pedido(7)
        val repositorio = PedidoRepositorioFake(listOf(original, pedido(8)))
        val viewModel = SeguimientoViewModel(repositorio, 7)

        assertTrue(repositorio.marcarEnviado(original))

        assertEquals(EstadoPedido.ENVIADO, viewModel.pedido.value?.estado)
        assertEquals(7, viewModel.pedido.value?.id)
    }
}
