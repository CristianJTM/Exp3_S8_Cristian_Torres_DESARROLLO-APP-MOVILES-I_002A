package com.duoc.pizzeriaapp.repositorio

import com.duoc.pizzeriaapp.modelo.Cliente
import com.duoc.pizzeriaapp.servicio.DatosDemo
import com.duoc.pizzeriaapp.servicio.Pizzeria
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Implementación real sobre la instancia única de DatosDemo.
// La Pizzeria es inyectable para poder probar con datos aislados.
class PizzeriaClienteRepositorio(
    private val pizzeria: Pizzeria = DatosDemo.instancia
) : ClienteRepositorio {

    private val _clientes = MutableStateFlow(pizzeria.listarClientes())
    override val clientes: StateFlow<List<Cliente>> = _clientes.asStateFlow()

    override fun registrar(cliente: Cliente): Cliente {
        val registrado = pizzeria.registrarCliente(cliente)
        _clientes.value = pizzeria.listarClientes()
        return registrado
    }

    override fun actualizar(cliente: Cliente): Boolean {
        val actualizado = pizzeria.actualizarCliente(cliente)
        if (actualizado) {
            _clientes.value = pizzeria.listarClientes()
        }
        return actualizado
    }

    override fun eliminar(cliente: Cliente): Boolean {
        val eliminado = pizzeria.eliminarCliente(cliente)
        if (eliminado) {
            _clientes.value = pizzeria.listarClientes()
        }
        return eliminado
    }
}
