package com.duoc.pizzeriaapp.modelo

import com.duoc.pizzeriaapp.utils.hashSha256
import com.duoc.pizzeriaapp.utils.normalizarRespuesta
import com.duoc.pizzeriaapp.utils.normalizarUsuario

// Personal autorizado de la pizzeria, separado de Cliente/Usuario.
// La contrasena se recibe en el constructor pero solo se conserva su hash SHA-256.
class Empleado(
    val nombre: String,
    usuario: String,
    contrasena: String,
    val preguntaSeguridad: String,
    respuestaSeguridad: String
) {
    val usuario: String = normalizarUsuario(usuario)
    val respuestaSeguridad: String = normalizarRespuesta(respuestaSeguridad)

    var contrasenaHash: String = hashSha256(contrasena)
        private set

    fun verificarContrasena(candidata: String): Boolean =
        contrasenaHash == hashSha256(candidata)

    fun verificarRespuesta(candidata: String): Boolean =
        respuestaSeguridad == normalizarRespuesta(candidata)

    fun restablecerContrasena(nuevaContrasena: String) {
        contrasenaHash = hashSha256(nuevaContrasena)
    }
}
