package com.duoc.pizzeriaapp

import com.duoc.pizzeriaapp.intents.IntentsPedido
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Pruebas JVM de la lectura pura del deep link de confirmación.
class IntentsPedidoTest {

    @Test
    fun `uri valida devuelve el id`() {
        assertEquals(1001, IntentsPedido.idDeConfirmacionDesdeTexto("pizzeriaapp://confirmacion/1001"))
    }

    @Test
    fun `esquema incorrecto devuelve null`() {
        assertNull(IntentsPedido.idDeConfirmacionDesdeTexto("https://confirmacion/1001"))
    }

    @Test
    fun `host incorrecto devuelve null`() {
        assertNull(IntentsPedido.idDeConfirmacionDesdeTexto("pizzeriaapp://otro/1001"))
    }

    @Test
    fun `id no numerico devuelve null`() {
        assertNull(IntentsPedido.idDeConfirmacionDesdeTexto("pizzeriaapp://confirmacion/abc"))
    }

    @Test
    fun `uri nula devuelve null`() {
        assertNull(IntentsPedido.idDeConfirmacionDesdeTexto(null))
    }
}
