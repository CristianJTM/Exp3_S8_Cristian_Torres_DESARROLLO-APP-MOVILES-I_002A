package com.duoc.pizzeriaapp.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.duoc.pizzeriaapp.modelo.Bebida
import com.duoc.pizzeriaapp.modelo.Cliente
import com.duoc.pizzeriaapp.modelo.EstadoPedido
import com.duoc.pizzeriaapp.modelo.ItemPedido
import com.duoc.pizzeriaapp.modelo.Pedido
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class PedidosViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun cliente(nombre: String = "Ana"): Cliente =
        Cliente(nombre, "+56 9 5555 1111", "ana@demo.com", "Centro")

    private fun pedido(
        id: Int,
        estado: EstadoPedido = EstadoPedido.EN_PREPARACION,
        precio: Double = 1000.0,
        fecha: LocalDate = LocalDate.now()
    ): Pedido =
        Pedido(
            id = id,
            cliente = Cliente("Cliente$id", "+56 9 5555 1111", "c$id@demo.com", "Centro"),
            itemsIniciales = listOf(ItemPedido(Bebida("Producto$id", precio), 1)),
            estado = estado,
            fecha = fecha
        )

    @Test
    fun `agrupa activos y enviados`() {
        val repositorio = PedidoRepositorioFake(
            listOf(
                pedido(1),
                pedido(2, EstadoPedido.ENVIADO),
                pedido(3, EstadoPedido.LISTO)
            )
        )
        val viewModel = PedidosViewModel(repositorio)

        assertEquals(listOf(1, 3), viewModel.pedidosActivos.value?.map { it.id })
        assertEquals(listOf(2), viewModel.pedidosEnviados.value?.map { it.id })
    }

    @Test
    fun `marcar enviado mueve el pedido al historial`() {
        val pedido = pedido(1)
        val viewModel = PedidosViewModel(PedidoRepositorioFake(listOf(pedido)))

        viewModel.marcarEnviado(pedido)

        assertTrue(viewModel.pedidosActivos.value.isNullOrEmpty())
        assertEquals(1, viewModel.pedidosEnviados.value?.size)
        assertEquals(EstadoPedido.ENVIADO, viewModel.pedidosEnviados.value?.first()?.estado)
        assertEquals("Pedido #1 marcado como enviado.", viewModel.mensaje.value)
    }

    @Test
    fun `marcar enviado rechaza transicion invalida`() {
        val pedido = pedido(1, EstadoPedido.ENVIADO)
        val viewModel = PedidosViewModel(PedidoRepositorioFake(listOf(pedido)))

        viewModel.marcarEnviado(pedido)

        assertEquals("No se puede marcar como enviado el pedido #1.", viewModel.mensaje.value)
        assertEquals(1, viewModel.pedidosEnviados.value?.size)
    }

    @Test
    fun `los pedidos registrados se publican sin refresco manual`() {
        val repositorio = PedidoRepositorioFake()
        val viewModel = PedidosViewModel(repositorio)

        repositorio.registrar(
            cliente(),
            listOf(ItemPedido(Bebida("Cola", 1000.0), 1)),
            null
        )

        assertEquals(1, viewModel.pedidosActivos.value?.size)
        assertTrue(viewModel.pedidosEnviados.value.isNullOrEmpty())
    }

    @Test
    fun `puede marcar enviado solo desde preparacion o en camino`() {
        val viewModel = PedidosViewModel(PedidoRepositorioFake())

        assertTrue(viewModel.puedeMarcarEnviado(pedido(1, EstadoPedido.EN_PREPARACION)))
        assertTrue(viewModel.puedeMarcarEnviado(pedido(2, EstadoPedido.EN_CAMINO)))
        assertFalse(viewModel.puedeMarcarEnviado(pedido(3, EstadoPedido.LISTO)))
        assertFalse(viewModel.puedeMarcarEnviado(pedido(4, EstadoPedido.ENVIADO)))
    }

    @Test
    fun `alEntrar limpia el mensaje anterior`() {
        val pedido = pedido(1)
        val viewModel = PedidosViewModel(PedidoRepositorioFake(listOf(pedido)))
        viewModel.marcarEnviado(pedido)

        viewModel.alEntrar()

        assertNull(viewModel.mensaje.value)
    }

    @Test
    fun `agrupa cancelados separados de activos y enviados`() {
        val repositorio = PedidoRepositorioFake(
            listOf(
                pedido(1),
                pedido(2, EstadoPedido.ENVIADO),
                pedido(3, EstadoPedido.CANCELADO),
                pedido(4, EstadoPedido.LISTO)
            )
        )
        val viewModel = PedidosViewModel(repositorio)

        assertEquals(listOf(1, 4), viewModel.pedidosActivos.value?.map { it.id })
        assertEquals(listOf(2), viewModel.pedidosEnviados.value?.map { it.id })
        assertEquals(listOf(3), viewModel.pedidosCancelados.value?.map { it.id })
    }

    @Test
    fun `cancelarPedido lo mueve a cancelados y publica mensaje`() {
        val pedido = pedido(1)
        val repositorio = PedidoRepositorioFake(listOf(pedido))
        val viewModel = PedidosViewModel(repositorio)

        assertTrue(viewModel.puedeCancelar(pedido))
        viewModel.cancelarPedido(pedido)

        assertTrue(viewModel.pedidosActivos.value.isNullOrEmpty())
        assertTrue(viewModel.pedidosEnviados.value.isNullOrEmpty())
        assertEquals(listOf(1), viewModel.pedidosCancelados.value?.map { it.id })
        val cancelado = requireNotNull(viewModel.pedidosCancelados.value?.firstOrNull())
        assertEquals(EstadoPedido.CANCELADO, cancelado.estado)
        assertEquals("Pedido #1 cancelado.", viewModel.mensaje.value)
        assertFalse(viewModel.puedeCancelar(cancelado))

        viewModel.cancelarPedido(pedido)
        assertEquals("No se puede cancelar el pedido #1.", viewModel.mensaje.value)
        assertEquals(1, viewModel.pedidosCancelados.value?.size)
    }

    @Test
    fun `puedeCancelar refleja los estados permitidos`() {
        val viewModel = PedidosViewModel(PedidoRepositorioFake())

        assertTrue(viewModel.puedeCancelar(pedido(1, EstadoPedido.EN_PREPARACION)))
        assertTrue(viewModel.puedeCancelar(pedido(2, EstadoPedido.LISTO)))
        assertTrue(viewModel.puedeCancelar(pedido(3, EstadoPedido.EN_CAMINO)))
        assertFalse(viewModel.puedeCancelar(pedido(4, EstadoPedido.ENVIADO)))
        assertFalse(viewModel.puedeCancelar(pedido(5, EstadoPedido.CANCELADO)))
    }

    @Test
    fun `filtra pedidos por estado`() {
        val repositorio = PedidoRepositorioFake(
            listOf(
                pedido(1),
                pedido(2, EstadoPedido.ENVIADO),
                pedido(3, EstadoPedido.CANCELADO),
                pedido(4, EstadoPedido.LISTO)
            )
        )
        val viewModel = PedidosViewModel(repositorio)

        viewModel.cambiarFiltro(FiltroPedidos.ACTIVOS)
        assertEquals(FiltroPedidos.ACTIVOS, viewModel.filtroPedidos.value)
        assertEquals(listOf(1, 4), viewModel.pedidosActivos.value?.map { it.id })
        assertTrue(viewModel.pedidosEnviados.value.isNullOrEmpty())
        assertTrue(viewModel.pedidosCancelados.value.isNullOrEmpty())

        viewModel.cambiarFiltro(FiltroPedidos.ENVIADOS)
        assertTrue(viewModel.pedidosActivos.value.isNullOrEmpty())
        assertEquals(listOf(2), viewModel.pedidosEnviados.value?.map { it.id })
        assertTrue(viewModel.pedidosCancelados.value.isNullOrEmpty())

        viewModel.cambiarFiltro(FiltroPedidos.CANCELADOS)
        assertTrue(viewModel.pedidosActivos.value.isNullOrEmpty())
        assertTrue(viewModel.pedidosEnviados.value.isNullOrEmpty())
        assertEquals(listOf(3), viewModel.pedidosCancelados.value?.map { it.id })

        viewModel.cambiarFiltro(FiltroPedidos.TODOS)
        assertEquals(listOf(1, 4), viewModel.pedidosActivos.value?.map { it.id })
        assertEquals(listOf(2), viewModel.pedidosEnviados.value?.map { it.id })
        assertEquals(listOf(3), viewModel.pedidosCancelados.value?.map { it.id })
    }

    @Test
    fun `ordena por fecha y por total`() {
        val viejo = pedido(1, precio = 5000.0, fecha = LocalDate.of(2026, 1, 1))
        val nuevo = pedido(2, precio = 1000.0, fecha = LocalDate.of(2026, 1, 5))
        val medio = pedido(3, precio = 9000.0, fecha = LocalDate.of(2026, 1, 3))
        val viewModel = PedidosViewModel(PedidoRepositorioFake(listOf(viejo, nuevo, medio)))

        assertEquals(listOf(2, 3, 1), viewModel.pedidosActivos.value?.map { it.id })

        viewModel.cambiarOrden(OrdenPedidos.TOTAL_DESC)

        assertEquals(OrdenPedidos.TOTAL_DESC, viewModel.ordenPedidos.value)
        assertEquals(listOf(3, 1, 2), viewModel.pedidosActivos.value?.map { it.id })
    }

    @Test
    fun `combina estado activos con rango de fechas inclusivo`() {
        val dentroInicio = pedido(1, EstadoPedido.EN_PREPARACION, fecha = LocalDate.of(2026, 1, 2))
        val dentroFin = pedido(2, EstadoPedido.LISTO, fecha = LocalDate.of(2026, 1, 5))
        val dentroMedio = pedido(3, EstadoPedido.EN_CAMINO, fecha = LocalDate.of(2026, 1, 4))
        val antes = pedido(4, EstadoPedido.EN_PREPARACION, fecha = LocalDate.of(2026, 1, 1))
        val despues = pedido(5, EstadoPedido.LISTO, fecha = LocalDate.of(2026, 1, 6))
        val enviadoEnRango = pedido(6, EstadoPedido.ENVIADO, fecha = LocalDate.of(2026, 1, 3))
        val canceladoEnRango = pedido(7, EstadoPedido.CANCELADO, fecha = LocalDate.of(2026, 1, 3))
        val repositorio = PedidoRepositorioFake(
            listOf(
                dentroInicio,
                dentroFin,
                dentroMedio,
                antes,
                despues,
                enviadoEnRango,
                canceladoEnRango
            )
        )
        val viewModel = PedidosViewModel(repositorio)

        viewModel.cambiarFiltro(FiltroPedidos.ACTIVOS)
        viewModel.cambiarDesde(LocalDate.of(2026, 1, 2))
        viewModel.cambiarHasta(LocalDate.of(2026, 1, 5))

        assertEquals(listOf(2, 3, 1), viewModel.pedidosActivos.value?.map { it.id })
        assertTrue(viewModel.pedidosEnviados.value.isNullOrEmpty())
        assertTrue(viewModel.pedidosCancelados.value.isNullOrEmpty())
        assertEquals(LocalDate.of(2026, 1, 2), viewModel.desde.value)
        assertEquals(LocalDate.of(2026, 1, 5), viewModel.hasta.value)
    }

    @Test
    fun `rango de fechas fuera de rango vacia activos y limpiar restaura la lista`() {
        val viejo = pedido(1, EstadoPedido.EN_PREPARACION, fecha = LocalDate.of(2025, 12, 31))
        val nuevo = pedido(2, EstadoPedido.ENVIADO, fecha = LocalDate.of(2026, 2, 10))
        val cancelado = pedido(3, EstadoPedido.CANCELADO, fecha = LocalDate.of(2026, 1, 15))
        val repositorio = PedidoRepositorioFake(listOf(viejo, nuevo, cancelado))
        val viewModel = PedidosViewModel(repositorio)

        viewModel.cambiarFiltro(FiltroPedidos.ACTIVOS)
        viewModel.cambiarDesde(LocalDate.of(2026, 1, 1))
        viewModel.cambiarHasta(LocalDate.of(2026, 1, 31))

        assertTrue(viewModel.pedidosActivos.value.isNullOrEmpty())
        assertTrue(viewModel.pedidosEnviados.value.isNullOrEmpty())
        assertTrue(viewModel.pedidosCancelados.value.isNullOrEmpty())

        // Mismo rango con TODOS muestra solo el pedido cancelado que cae dentro.
        viewModel.cambiarFiltro(FiltroPedidos.TODOS)
        assertTrue(viewModel.pedidosActivos.value.isNullOrEmpty())
        assertTrue(viewModel.pedidosEnviados.value.isNullOrEmpty())
        assertEquals(listOf(3), viewModel.pedidosCancelados.value?.map { it.id })

        viewModel.limpiarFiltroFechas()

        assertNull(viewModel.desde.value)
        assertNull(viewModel.hasta.value)
        assertEquals(listOf(1), viewModel.pedidosActivos.value?.map { it.id })
        assertEquals(listOf(2), viewModel.pedidosEnviados.value?.map { it.id })
        assertEquals(listOf(3), viewModel.pedidosCancelados.value?.map { it.id })
    }
}
