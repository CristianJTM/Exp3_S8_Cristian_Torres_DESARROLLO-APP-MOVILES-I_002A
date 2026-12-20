package com.duoc.pizzeriaapp.servicio

import com.duoc.pizzeriaapp.modelo.EstadoPedido
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Verifica el dato de demostración usado por la pantalla de seguimiento.
class DatosDemoTest {

    @Test
    fun `el segundo pedido demo queda en camino con repartidor`() {
        val pizzeria = DatosDemo.crearPizzeria()
        val pedido = pizzeria.listarPedidos()[1]

        assertEquals(EstadoPedido.EN_CAMINO, pedido.estado)
        assertNotNull(pedido.repartidor)
        assertEquals("Norte", pedido.repartidor?.zona)
    }

    @Test
    fun `el empleado demo existe y acepta su contrasena y respuesta`() {
        val pizzeria = DatosDemo.crearPizzeria()
        val empleado = pizzeria.obtenerEmpleadoPorUsuario("admin")

        assertNotNull(empleado)
        assertEquals("Administrador", empleado?.nombre)
        assertTrue(empleado?.verificarContrasena("admin123") == true)
        assertTrue(empleado?.verificarRespuesta("  firulais ") == true)
    }
}
