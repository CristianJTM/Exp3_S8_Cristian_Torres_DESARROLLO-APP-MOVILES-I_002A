package com.duoc.pizzeriaapp.repositorio

import com.duoc.pizzeriaapp.modelo.Bebida
import com.duoc.pizzeriaapp.modelo.Cliente
import com.duoc.pizzeriaapp.modelo.Empleado
import com.duoc.pizzeriaapp.modelo.EstadoPedido
import com.duoc.pizzeriaapp.modelo.ItemPedido
import com.duoc.pizzeriaapp.servicio.Catalogo
import com.duoc.pizzeriaapp.servicio.Inventario
import com.duoc.pizzeriaapp.servicio.Pizzeria
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RepositoriosTest {

    // Pizzeria aislada: una bebida no descuenta ingredientes.
    private fun crearPizzeria(): Pizzeria {
        val catalogo = Catalogo()
        catalogo.agregar(Bebida("Bebida Cola 1.5L", 2990.0))
        return Pizzeria(catalogo.listar(), Inventario(mapOf("Masa" to 10)), emptyList())
    }

    private fun crearCliente(nombre: String = "Ana"): Cliente =
        Cliente(nombre, "+56 9 5555 1111", "ana@demo.com", "Centro")

    @Test
    fun `cliente repositorio lista y registra sobre la misma fuente`() {
        val repositorio = PizzeriaClienteRepositorio(crearPizzeria())

        assertTrue(repositorio.clientes.value.isEmpty())
        val registrado = repositorio.registrar(crearCliente())

        assertEquals("Ana", registrado.nombre)
        assertEquals(1, repositorio.clientes.value.size)
    }

    @Test
    fun `cliente repositorio devuelve el existente sin duplicar`() {
        val repositorio = PizzeriaClienteRepositorio(crearPizzeria())
        val cliente = crearCliente()

        val primero = repositorio.registrar(cliente)
        val segundo = repositorio.registrar(crearCliente())

        assertTrue(primero === segundo)
        assertEquals(1, repositorio.clientes.value.size)
    }

    @Test
    fun `producto repositorio publica el catalogo`() {
        val repositorio = PizzeriaProductoRepositorio(crearPizzeria())

        val productos = repositorio.productos.value

        assertEquals(1, productos.size)
        assertEquals("Bebida Cola 1.5L", productos.first().nombre)
    }

    @Test
    fun `pedido repositorio registra y publica`() {
        val pizzeria = crearPizzeria()
        val repositorio = PizzeriaPedidoRepositorio(pizzeria)
        val cliente = pizzeria.registrarCliente(crearCliente())

        val pedido = repositorio.registrar(
            cliente,
            listOf(ItemPedido(pizzeria.productos.first(), 1)),
            "demo"
        )

        assertNotNull(pedido)
        assertEquals(1, repositorio.pedidos.value.size)
    }

    @Test
    fun `pedido repositorio rechaza carrito vacio`() {
        val pizzeria = crearPizzeria()
        val repositorio = PizzeriaPedidoRepositorio(pizzeria)
        val cliente = pizzeria.registrarCliente(crearCliente())

        assertNull(repositorio.registrar(cliente, emptyList(), null))
        assertTrue(repositorio.pedidos.value.isEmpty())
    }

    @Test
    fun `pedido repositorio publica el cambio de estado al marcar enviado`() {
        val pizzeria = crearPizzeria()
        val repositorio = PizzeriaPedidoRepositorio(pizzeria)
        val cliente = pizzeria.registrarCliente(crearCliente())
        val pedido = repositorio.registrar(
            cliente,
            listOf(ItemPedido(pizzeria.productos.first(), 1)),
            null
        )
        assertNotNull(pedido)

        val registrado = requireNotNull(pedido)
        assertTrue(repositorio.marcarEnviado(registrado))
        assertEquals(
            EstadoPedido.ENVIADO,
            repositorio.pedidos.value.first { it.id == registrado.id }.estado
        )
        assertFalse(repositorio.marcarEnviado(registrado))
    }

    @Test
    fun `pedido repositorio obtiene por id y devuelve null si no existe`() {
        val pizzeria = crearPizzeria()
        val repositorio = PizzeriaPedidoRepositorio(pizzeria)
        val cliente = pizzeria.registrarCliente(crearCliente())
        val pedido = repositorio.registrar(
            cliente,
            listOf(ItemPedido(pizzeria.productos.first(), 1)),
            null
        )
        assertNotNull(pedido)

        val registrado = requireNotNull(pedido)
        assertEquals(registrado.id, repositorio.obtenerPorId(registrado.id)?.id)
        assertNull(repositorio.obtenerPorId(registrado.id + 1))
    }

    @Test
    fun `cliente repositorio actualiza y elimina publicando la lista`() {
        val repositorio = PizzeriaClienteRepositorio(crearPizzeria())
        val original = repositorio.registrar(crearCliente())
        val editado = original.copiar(nombre = "Ana Editada", correo = "ana.editada@demo.com")

        assertTrue(repositorio.actualizar(editado))
        assertEquals("Ana Editada", repositorio.clientes.value.single().nombre)
        assertEquals(original.id, repositorio.clientes.value.single().id)

        assertTrue(repositorio.eliminar(editado))
        assertTrue(repositorio.clientes.value.isEmpty())
        assertFalse(repositorio.eliminar(editado))
        assertFalse(repositorio.actualizar(original))
    }

    @Test
    fun `pedido repositorio elimina cancelando y rechaza transiciones invalidas`() {
        val pizzeria = crearPizzeria()
        val repositorio = PizzeriaPedidoRepositorio(pizzeria)
        val cliente = pizzeria.registrarCliente(crearCliente())
        val pedido = requireNotNull(
            repositorio.registrar(
                cliente,
                listOf(ItemPedido(pizzeria.productos.first(), 1)),
                null
            )
        )

        assertTrue(repositorio.eliminar(pedido))
        assertEquals(
            EstadoPedido.CANCELADO,
            repositorio.pedidos.value.first { it.id == pedido.id }.estado
        )
        assertFalse(repositorio.eliminar(pedido))

        val enviado = requireNotNull(
            repositorio.registrar(
                cliente,
                listOf(ItemPedido(pizzeria.productos.first(), 1)),
                null
            )
        )
        assertTrue(repositorio.marcarEnviado(enviado))
        assertFalse(repositorio.eliminar(enviado))
        assertEquals(
            EstadoPedido.ENVIADO,
            repositorio.pedidos.value.first { it.id == enviado.id }.estado
        )
    }

    @Test
    fun `empleado repositorio autentica y restablece contrasena`() {
        val pizzeria = crearPizzeria()
        pizzeria.registrarEmpleado(
            Empleado(
                nombre = "Administrador",
                usuario = "admin",
                contrasena = "admin123",
                preguntaSeguridad = "¿Mascota?",
                respuestaSeguridad = "Firulais"
            )
        )
        val repositorio = PizzeriaEmpleadoRepositorio(pizzeria)

        assertNotNull(repositorio.autenticar(" Admin ", "admin123"))
        assertNull(repositorio.autenticar("admin", "incorrecta"))
        assertNull(repositorio.autenticar("inexistente", "admin123"))
        assertEquals("admin", repositorio.obtenerPorUsuario("ADMIN")?.usuario)

        assertTrue(repositorio.restablecerContrasena("admin", "nuevaClave"))
        assertNull(repositorio.autenticar("admin", "admin123"))
        assertNotNull(repositorio.autenticar("admin", "nuevaClave"))
        assertFalse(repositorio.restablecerContrasena("inexistente", "x"))
    }

    @Test
    fun `provider comparte la misma fuente entre repositorios`() {
        val cliente = Cliente("Provider Demo", "+56 9 5555 9999", "provider@demo.com", "Sur")
        RepositorioProvider.clientes.registrar(cliente)

        assertTrue(RepositorioProvider.clientes.clientes.value.contains(cliente))
        // El mismo cliente es válido para registrar un pedido por el otro repositorio.
        val pedido = RepositorioProvider.pedidos.registrar(
            cliente,
            listOf(ItemPedido(RepositorioProvider.productos.productos.value.first(), 1)),
            "provider"
        )
        assertNotNull(pedido)
        assertTrue(RepositorioProvider.pedidos.pedidos.value.isNotEmpty())
    }
}
