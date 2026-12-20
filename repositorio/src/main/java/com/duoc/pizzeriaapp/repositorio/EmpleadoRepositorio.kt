package com.duoc.pizzeriaapp.repositorio

import com.duoc.pizzeriaapp.modelo.Empleado

// Contrato de acceso al personal autorizado: login y recuperacion de contrasena.
interface EmpleadoRepositorio {

    // Devuelve el empleado solo si las credenciales son correctas.
    fun autenticar(usuario: String, contrasena: String): Empleado?

    // Busca por usuario normalizado; null si no existe.
    fun obtenerPorUsuario(usuario: String): Empleado?

    // Cambia la contrasena; el ViewModel valida antes la respuesta de seguridad.
    fun restablecerContrasena(usuario: String, nuevaContrasena: String): Boolean
}
