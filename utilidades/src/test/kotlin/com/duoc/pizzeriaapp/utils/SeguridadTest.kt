package com.duoc.pizzeriaapp.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SeguridadTest {

    @Test
    fun `hash sha256 coincide con un vector conocido`() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            hashSha256("abc")
        )
        assertEquals(64, hashSha256("admin123").length)
        assertNotEquals("admin123", hashSha256("admin123"))
    }

    @Test
    fun `normaliza respuestas y usuarios`() {
        assertEquals("firulais", normalizarRespuesta("  FiRuLaIs  "))
        assertEquals("admin", normalizarUsuario("  ADMIN "))
    }
}
