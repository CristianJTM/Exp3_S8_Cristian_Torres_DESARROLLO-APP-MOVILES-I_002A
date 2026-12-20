package com.duoc.pizzeriaapp.repositorio

import com.duoc.pizzeriaapp.modelo.Empleado
import com.duoc.pizzeriaapp.servicio.DatosDemo
import com.duoc.pizzeriaapp.servicio.Pizzeria

// Implementación real sobre la instancia única de DatosDemo.
class PizzeriaEmpleadoRepositorio(
    private val pizzeria: Pizzeria = DatosDemo.instancia
) : EmpleadoRepositorio {

    override fun autenticar(usuario: String, contrasena: String): Empleado? {
        val empleado: Empleado = pizzeria.obtenerEmpleadoPorUsuario(usuario) ?: return null
        return if (empleado.verificarContrasena(contrasena)) empleado else null
    }

    override fun obtenerPorUsuario(usuario: String): Empleado? =
        pizzeria.obtenerEmpleadoPorUsuario(usuario)

    override fun restablecerContrasena(usuario: String, nuevaContrasena: String): Boolean =
        pizzeria.restablecerContrasenaEmpleado(usuario, nuevaContrasena)
}
