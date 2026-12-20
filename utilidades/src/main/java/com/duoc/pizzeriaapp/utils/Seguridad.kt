package com.duoc.pizzeriaapp.utils

import java.security.MessageDigest

private const val ALGORITMO_HASH: String = "SHA-256"
private const val DIGITOS_HEX: String = "0123456789abcdef"

// Hash simple de la stdlib de Java; documentado como limitacion academica (sin sal).
fun hashSha256(texto: String): String {
    val bytes: ByteArray = MessageDigest.getInstance(ALGORITMO_HASH)
        .digest(texto.toByteArray(Charsets.UTF_8))
    val resultado = StringBuilder(bytes.size * 2)
    for (byte in bytes) {
        val valor = byte.toInt() and 0xFF
        resultado.append(DIGITOS_HEX[valor ushr 4])
        resultado.append(DIGITOS_HEX[valor and 0x0F])
    }
    return resultado.toString()
}

// Normalizacion para comparar respuestas de seguridad sin fragilidad por formato.
fun normalizarRespuesta(texto: String): String = texto.trim().lowercase()

// Normalizacion del usuario de acceso para evitar fallos por mayusculas o espacios.
fun normalizarUsuario(texto: String): String = texto.trim().lowercase()
