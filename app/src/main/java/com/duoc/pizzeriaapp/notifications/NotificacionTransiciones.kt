package com.duoc.pizzeriaapp.notifications

import com.duoc.pizzeriaapp.modelo.EstadoPedido

// Decide si un cambio de estado merece notificación local.
// La primera emisión (anterior == null) solo siembra la base y no notifica.
internal fun requiereNotificacion(anterior: EstadoPedido?, nuevo: EstadoPedido): Boolean =
    anterior != null &&
        anterior != nuevo &&
        (nuevo == EstadoPedido.EN_CAMINO || nuevo == EstadoPedido.ENVIADO)
