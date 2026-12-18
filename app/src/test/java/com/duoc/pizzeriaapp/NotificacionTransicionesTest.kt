package com.duoc.pizzeriaapp

import com.duoc.pizzeriaapp.modelo.EstadoPedido
import com.duoc.pizzeriaapp.notifications.requiereNotificacion
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Pruebas de la regla pura que decide cuándo notificar un pedido.
class NotificacionTransicionesTest {

    @Test
    fun `primera emision no notifica`() {
        assertFalse(requiereNotificacion(null, EstadoPedido.EN_CAMINO))
        assertFalse(requiereNotificacion(null, EstadoPedido.ENVIADO))
    }

    @Test
    fun `transicion a en camino notifica`() {
        assertTrue(requiereNotificacion(EstadoPedido.LISTO, EstadoPedido.EN_CAMINO))
    }

    @Test
    fun `transicion a enviado notifica`() {
        assertTrue(requiereNotificacion(EstadoPedido.EN_PREPARACION, EstadoPedido.ENVIADO))
        assertTrue(requiereNotificacion(EstadoPedido.EN_CAMINO, EstadoPedido.ENVIADO))
    }

    @Test
    fun `otras transiciones no notifican`() {
        assertFalse(requiereNotificacion(EstadoPedido.EN_PREPARACION, EstadoPedido.LISTO))
        assertFalse(requiereNotificacion(EstadoPedido.EN_PREPARACION, EstadoPedido.EN_PREPARACION))
        assertFalse(requiereNotificacion(EstadoPedido.ENVIADO, EstadoPedido.ENVIADO))
    }
}
