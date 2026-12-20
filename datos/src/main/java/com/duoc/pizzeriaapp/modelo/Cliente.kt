package com.duoc.pizzeriaapp.modelo

import com.duoc.pizzeriaapp.utils.SecuenciaClientes

class Cliente(
    nombre: String,
    contacto: String,
    val correo: String,
    val zona: String,
    val id: Int = SecuenciaClientes.siguiente()
) : Usuario(nombre, contacto) {

    operator fun component1(): String = nombre

    operator fun component2(): String = correo

    operator fun component3(): String = contacto

    // Crea una version editada conservando el identificador estable del cliente.
    fun copiar(
        nombre: String = this.nombre,
        contacto: String = this.contacto,
        correo: String = this.correo,
        zona: String = this.zona
    ): Cliente = Cliente(nombre, contacto, correo, zona, id)

    override fun describir(): String {
        return "Cliente: $nombre - Teléfono: $contacto - Correo: $correo - Zona: $zona"
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) {
            return true
        }
        if (other !is Cliente) {
            return false
        }
        return nombre == other.nombre && correo == other.correo
    }

    override fun hashCode(): Int {
        return 31 * nombre.hashCode() + correo.hashCode()
    }
}
