package com.duoc.pizzeriaapp.utils

// Fuente unica de identificadores estables para clientes registrados y copias.
object SecuenciaClientes {
    private var ultimoId: Int = 2000

    fun siguiente(): Int {
        ultimoId += 1
        return ultimoId
    }
}
