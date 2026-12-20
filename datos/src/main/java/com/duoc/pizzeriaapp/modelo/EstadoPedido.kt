package com.duoc.pizzeriaapp.modelo

enum class EstadoPedido(val descripcion: String) {
    EN_PREPARACION("En preparación"),
    LISTO("Listo"),
    EN_CAMINO("En camino"),
    ENVIADO("Enviado"),
    // Al final para conservar el orden relativo usado por Pedido.plus.
    CANCELADO("Cancelado")
}
