package com.duoc.pizzeriaapp.servicio

import com.duoc.pizzeriaapp.modelo.Bebida
import com.duoc.pizzeriaapp.modelo.Cliente
import com.duoc.pizzeriaapp.modelo.Empleado
import com.duoc.pizzeriaapp.modelo.EstadoPedido
import com.duoc.pizzeriaapp.modelo.ItemPedido
import com.duoc.pizzeriaapp.modelo.Pedido
import com.duoc.pizzeriaapp.modelo.Pizza
import com.duoc.pizzeriaapp.modelo.Repartidor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PizzeriaTest {

    private fun crearPizzeria(): Pizzeria {
        val catalogo = Catalogo()
        catalogo.agregar(Bebida("Bebida Cola 1.5L", 2990.0))
        return Pizzeria(catalogo.listar(), Inventario(mapOf("Masa" to 1)), emptyList())
    }

    private fun registrarPedidoDemo(pizzeria: Pizzeria): Pedido {
        val cliente = Cliente("Ana", "+56 9 5555 1111", "ana@demo.com", "Centro")
        return requireNotNull(
            pizzeria.registrarPedido(
                cliente,
                listOf(ItemPedido(pizzeria.productos.first(), 1)),
                null
            )
        )
    }

    @Test
    fun `registrar cliente no duplica por nombre y correo`() {
        val pizzeria = crearPizzeria()
        pizzeria.registrarCliente(Cliente("Ana Pérez", "+56 9 5555 1111", "ana@demo.com", "Centro"))
        pizzeria.registrarCliente(Cliente("Ana Pérez", "+56 9 5555 1111", "ana@demo.com", "Centro"))
        assertEquals(1, pizzeria.listarClientes().size)
    }

    @Test
    fun `registrar pedido sin items devuelve null`() {
        val pizzeria = crearPizzeria()
        val cliente = Cliente("Ana", "+56 9 5555 1111", "ana@demo.com", "Centro")
        assertNull(pizzeria.registrarPedido(cliente, emptyList(), null))
    }

    @Test
    fun `registrar pedido valido lo agrega`() {
        val pizzeria = crearPizzeria()
        val cliente = Cliente("Ana", "+56 9 5555 1111", "ana@demo.com", "Centro")
        val pedido = pizzeria.registrarPedido(
            cliente,
            listOf(ItemPedido(pizzeria.productos.first(), 1)),
            "demo"
        )
        assertEquals(1, pizzeria.listarPedidos().size)
        assertEquals(pedido, pizzeria.listarPedidos().first())
    }

    @Test
    fun `registrar pedido con inventario insuficiente devuelve null`() {
        val catalogo = Catalogo()
        catalogo.agregar(Pizza("Margarita", 10990.0, mapOf("Masa" to 1)))
        val pizzeria = Pizzeria(catalogo.listar(), Inventario(emptyMap()), emptyList())
        val cliente = Cliente("Ana", "+56 9 5555 1111", "ana@demo.com", "Centro")

        assertNull(
            pizzeria.registrarPedido(
                cliente,
                listOf(ItemPedido(pizzeria.productos.first(), 1)),
                null
            )
        )
        assertEquals(0, pizzeria.listarPedidos().size)
    }

    @Test
    fun `marcar enviado cambia el estado a ENVIADO`() {
        val pizzeria = crearPizzeria()
        val cliente = Cliente("Ana", "+56 9 5555 1111", "ana@demo.com", "Centro")
        val pedido = requireNotNull(
            pizzeria.registrarPedido(
                cliente,
                listOf(ItemPedido(pizzeria.productos.first(), 1)),
                null
            )
        )

        assertTrue(pizzeria.marcarEnviado(pedido))
        assertEquals(EstadoPedido.ENVIADO, pedido.estado)
    }

    @Test
    fun `actualizar cliente reemplaza por id y conserva la lista`() {
        val pizzeria = crearPizzeria()
        val original = pizzeria.registrarCliente(
            Cliente("Ana Pérez", "+56 9 5555 1111", "ana@demo.com", "Centro")
        )
        val editado = original.copiar(nombre = "Ana Editada", zona = "Sur")

        assertTrue(pizzeria.actualizarCliente(editado))
        assertEquals(1, pizzeria.listarClientes().size)
        assertEquals("Ana Editada", pizzeria.listarClientes().first().nombre)
        assertEquals("Sur", pizzeria.listarClientes().first().zona)
        assertEquals(original.id, pizzeria.listarClientes().first().id)
        assertFalse(pizzeria.actualizarCliente(Cliente("Inexistente", "+56 9 0000 0000", "x@demo.com", "Centro")))
    }

    @Test
    fun `eliminar cliente lo quita por id y rechaza inexistente`() {
        val pizzeria = crearPizzeria()
        val cliente = pizzeria.registrarCliente(
            Cliente("Ana Pérez", "+56 9 5555 1111", "ana@demo.com", "Centro")
        )

        assertTrue(pizzeria.eliminarCliente(cliente))
        assertTrue(pizzeria.listarClientes().isEmpty())
        assertFalse(pizzeria.eliminarCliente(cliente))
    }

    @Test
    fun `un pedido en preparacion se puede cancelar y queda terminal`() {
        val pizzeria = crearPizzeria()
        val pedido = registrarPedidoDemo(pizzeria)

        assertTrue(pedido.puedeCancelarse())
        assertTrue(pizzeria.cancelarPedido(pedido))
        assertEquals(EstadoPedido.CANCELADO, pedido.estado)
        assertFalse(pedido.puedeCancelarse())
        assertFalse(pizzeria.cancelarPedido(pedido))
        assertFalse(pedido.cambiarEstado(EstadoPedido.LISTO))
        assertFalse(pedido.cambiarEstado(EstadoPedido.ENVIADO))
    }

    @Test
    fun `un pedido enviado no se puede cancelar`() {
        val pizzeria = crearPizzeria()
        val pedido = registrarPedidoDemo(pizzeria)
        assertTrue(pizzeria.marcarEnviado(pedido))

        assertFalse(pedido.puedeCancelarse())
        assertFalse(pizzeria.cancelarPedido(pedido))
        assertEquals(EstadoPedido.ENVIADO, pedido.estado)
    }

    @Test
    fun `un pedido listo o en camino se puede cancelar`() {
        val pizzeria = crearPizzeria()
        val listo = registrarPedidoDemo(pizzeria)
        assertTrue(listo.cambiarEstado(EstadoPedido.LISTO))
        assertTrue(listo.puedeCancelarse())
        assertTrue(pizzeria.cancelarPedido(listo))

        val enCamino = registrarPedidoDemo(pizzeria)
        assertTrue(enCamino.cambiarEstado(EstadoPedido.LISTO))
        enCamino.asignarRepartidor(Repartidor("Camila", "+56 9 1111 1111", "Centro", 1.2))
        assertTrue(enCamino.cambiarEstado(EstadoPedido.EN_CAMINO))
        assertTrue(enCamino.puedeCancelarse())
        assertTrue(pizzeria.cancelarPedido(enCamino))
        assertEquals(EstadoPedido.CANCELADO, enCamino.estado)
    }

    @Test
    fun `combinar con un pedido cancelado conserva CANCELADO`() {
        val pizzeria = crearPizzeria()
        val cancelado = registrarPedidoDemo(pizzeria)
        assertTrue(pizzeria.cancelarPedido(cancelado))
        val normal = registrarPedidoDemo(pizzeria)

        val combinado = cancelado + normal
        val inverso = normal + cancelado

        assertEquals(EstadoPedido.CANCELADO, combinado?.estado)
        assertEquals(EstadoPedido.CANCELADO, inverso?.estado)
    }

    @Test
    fun `registra empleado sin duplicar por usuario y restablece contrasena`() {
        val pizzeria = crearPizzeria()
        val empleado = Empleado(
            nombre = "Administrador",
            usuario = "admin",
            contrasena = "admin123",
            preguntaSeguridad = "¿Mascota?",
            respuestaSeguridad = "Firulais"
        )

        val registrado = pizzeria.registrarEmpleado(empleado)
        val duplicado = pizzeria.registrarEmpleado(
            Empleado("Otro", " ADMIN ", "otra", "¿Mascota?", "Firulais")
        )

        assertTrue(registrado === empleado)
        assertTrue(duplicado === empleado)
        assertEquals(1, pizzeria.listarEmpleados().size)
        assertTrue(pizzeria.obtenerEmpleadoPorUsuario("  AdMiN ") === empleado)
        assertTrue(pizzeria.restablecerContrasenaEmpleado("admin", "nueva123"))
        assertFalse(empleado.verificarContrasena("admin123"))
        assertTrue(empleado.verificarContrasena("nueva123"))
        assertFalse(pizzeria.restablecerContrasenaEmpleado("inexistente", "x"))
    }

    @Test
    fun `un pedido enviado no puede volver a enviarse`() {
        val pizzeria = crearPizzeria()
        val cliente = Cliente("Ana", "+56 9 5555 1111", "ana@demo.com", "Centro")
        val pedido = requireNotNull(
            pizzeria.registrarPedido(
                cliente,
                listOf(ItemPedido(pizzeria.productos.first(), 1)),
                null
            )
        )

        assertTrue(pizzeria.marcarEnviado(pedido))
        assertFalse(pizzeria.marcarEnviado(pedido))
    }

    @Test
    fun `un pedido en preparacion pasa a listo`() {
        val pedido = registrarPedidoDemo(crearPizzeria())

        assertTrue(pedido.cambiarEstado(EstadoPedido.LISTO))
        assertEquals(EstadoPedido.LISTO, pedido.estado)
    }

    @Test
    fun `un pedido listo no pasa a en camino sin repartidor`() {
        val pedido = registrarPedidoDemo(crearPizzeria())
        pedido.cambiarEstado(EstadoPedido.LISTO)

        assertFalse(pedido.cambiarEstado(EstadoPedido.EN_CAMINO))
        assertEquals(EstadoPedido.LISTO, pedido.estado)
    }

    @Test
    fun `un pedido listo con repartidor pasa a en camino`() {
        val pedido = registrarPedidoDemo(crearPizzeria())
        pedido.cambiarEstado(EstadoPedido.LISTO)
        pedido.asignarRepartidor(Repartidor("Camila", "+56 9 1111 1111", "Centro", 1.2))

        assertTrue(pedido.cambiarEstado(EstadoPedido.EN_CAMINO))
        assertEquals(EstadoPedido.EN_CAMINO, pedido.estado)
    }

    @Test
    fun `un pedido en camino pasa a enviado`() {
        val pizzeria = crearPizzeria()
        val pedido = registrarPedidoDemo(pizzeria)
        pedido.cambiarEstado(EstadoPedido.LISTO)
        pedido.asignarRepartidor(Repartidor("Camila", "+56 9 1111 1111", "Centro", 1.2))
        pedido.cambiarEstado(EstadoPedido.EN_CAMINO)

        assertTrue(pizzeria.marcarEnviado(pedido))
        assertEquals(EstadoPedido.ENVIADO, pedido.estado)
    }

    @Test
    fun `un pedido enviado es terminal`() {
        val pizzeria = crearPizzeria()
        val pedido = registrarPedidoDemo(pizzeria)
        assertTrue(pizzeria.marcarEnviado(pedido))

        assertFalse(pedido.cambiarEstado(EstadoPedido.LISTO))
        assertFalse(pedido.cambiarEstado(EstadoPedido.EN_CAMINO))
        assertFalse(pedido.cambiarEstado(EstadoPedido.EN_PREPARACION))
        assertFalse(pedido.cambiarEstado(EstadoPedido.ENVIADO))
        assertEquals(EstadoPedido.ENVIADO, pedido.estado)
    }
}
