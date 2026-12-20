package com.duoc.pizzeriaapp.modelo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmpleadoTest {

    private fun empleado(usuario: String = "admin"): Empleado = Empleado(
        nombre = "Administrador",
        usuario = usuario,
        contrasena = "admin123",
        preguntaSeguridad = "¿Cuál es el nombre de tu primera mascota?",
        respuestaSeguridad = "Firulais"
    )

    @Test
    fun `normaliza usuario y respuesta y no guarda la contrasena en claro`() {
        val empleado = empleado(usuario = "  AdMiN ")

        assertEquals("admin", empleado.usuario)
        assertEquals("firulais", empleado.respuestaSeguridad)
        assertEquals(64, empleado.contrasenaHash.length)
        assertNotEquals("admin123", empleado.contrasenaHash)
    }

    @Test
    fun `verifica contrasena y respuesta normalizada`() {
        val empleado = empleado()

        assertTrue(empleado.verificarContrasena("admin123"))
        assertFalse(empleado.verificarContrasena("otra"))
        assertTrue(empleado.verificarRespuesta("  FIRULAIS "))
        assertFalse(empleado.verificarRespuesta("firulais2"))
    }

    @Test
    fun `restablecer contrasena cambia solo el hash`() {
        val empleado = empleado()
        val hashAnterior = empleado.contrasenaHash

        empleado.restablecerContrasena("nuevaClave456")

        assertNotEquals(hashAnterior, empleado.contrasenaHash)
        assertFalse(empleado.verificarContrasena("admin123"))
        assertTrue(empleado.verificarContrasena("nuevaClave456"))
    }
}
