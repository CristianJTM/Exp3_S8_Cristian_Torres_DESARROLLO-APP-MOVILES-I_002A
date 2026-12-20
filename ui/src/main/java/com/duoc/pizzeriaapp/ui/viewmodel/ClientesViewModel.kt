package com.duoc.pizzeriaapp.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duoc.pizzeriaapp.modelo.Cliente
import com.duoc.pizzeriaapp.repositorio.ClienteRepositorio
import com.duoc.pizzeriaapp.utils.ZONAS_REPARTO
import com.duoc.pizzeriaapp.utils.normalizarTelefono
import com.duoc.pizzeriaapp.utils.validarCorreo
import com.duoc.pizzeriaapp.utils.validarTextoObligatorio
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

enum class OrdenClientes(val etiqueta: String) {
    NOMBRE_ASC("A-Z"),
    NOMBRE_DESC("Z-A")
}

// Lista de clientes con CRUD, filtro por texto y orden alfabetico.
// La lista visible se recalcula una vez por emision, no en cada recomposicion.
class ClientesViewModel(
    private val clienteRepositorio: ClienteRepositorio
) : ViewModel() {

    private val _clientes = MutableLiveData(clienteRepositorio.clientes.value)
    val clientes: LiveData<List<Cliente>> = _clientes

    private val _clientesFiltrados = MutableLiveData<List<Cliente>>(emptyList())
    val clientesFiltrados: LiveData<List<Cliente>> = _clientesFiltrados

    private val filtroState = MutableStateFlow("")
    private val ordenState = MutableStateFlow(OrdenClientes.NOMBRE_ASC)

    private val _filtro = MutableLiveData("")
    val filtro: LiveData<String> = _filtro

    private val _orden = MutableLiveData(OrdenClientes.NOMBRE_ASC)
    val orden: LiveData<OrdenClientes> = _orden

    val zonas: List<String> = ZONAS_REPARTO

    private val _clienteEnEdicion = MutableLiveData<Cliente?>(null)
    val clienteEnEdicion: LiveData<Cliente?> = _clienteEnEdicion

    private val _errorNombre = MutableLiveData<String?>(null)
    val errorNombre: LiveData<String?> = _errorNombre

    private val _errorContacto = MutableLiveData<String?>(null)
    val errorContacto: LiveData<String?> = _errorContacto

    private val _errorCorreo = MutableLiveData<String?>(null)
    val errorCorreo: LiveData<String?> = _errorCorreo

    private val _errorZona = MutableLiveData<String?>(null)
    val errorZona: LiveData<String?> = _errorZona

    private val _mensaje = MutableLiveData<String?>(null)
    val mensaje: LiveData<String?> = _mensaje

    init {
        viewModelScope.launch {
            clienteRepositorio.clientes.collect { actuales ->
                _clientes.value = actuales
            }
        }
        viewModelScope.launch {
            combine(clienteRepositorio.clientes, filtroState, ordenState) { actuales, filtro, orden ->
                aplicarFiltroYOrden(actuales, filtro, orden)
            }.collect { _clientesFiltrados.value = it }
        }
    }

    fun cambiarFiltro(texto: String) {
        _filtro.value = texto
        filtroState.value = texto
        _mensaje.value = null
    }

    fun cambiarOrden(nuevoOrden: OrdenClientes) {
        _orden.value = nuevoOrden
        ordenState.value = nuevoOrden
    }

    fun iniciarEdicion(cliente: Cliente) {
        _clienteEnEdicion.value = cliente
        limpiarErroresEdicion()
        _mensaje.value = null
    }

    fun cancelarEdicion() {
        _clienteEnEdicion.value = null
        limpiarErroresEdicion()
    }

    // Valida igual que el registro y reemplaza por id estable.
    fun guardarEdicion(nombre: String, contacto: String, correo: String, zona: String): Boolean {
        val original: Cliente = _clienteEnEdicion.value ?: return false

        val nombreValido = validarTextoObligatorio(nombre)
        _errorNombre.value = if (nombreValido == null) "El nombre es obligatorio." else null
        val telefonoValido = normalizarTelefono(contacto)
        _errorContacto.value = if (telefonoValido == null) {
            "Teléfono no válido (ej: +56 9 5555 1111)."
        } else {
            null
        }
        val correoValido = validarCorreo(correo)
        _errorCorreo.value = if (correoValido == null) "Correo no válido." else null
        val zonaValida = validarTextoObligatorio(zona)
        _errorZona.value = if (zonaValida == null) "Selecciona una zona." else null

        if (nombreValido == null || telefonoValido == null || correoValido == null || zonaValida == null) {
            return false
        }

        val actualizado = original.copiar(
            nombre = nombreValido,
            contacto = telefonoValido,
            correo = correoValido,
            zona = zonaValida
        )
        if (!clienteRepositorio.actualizar(actualizado)) {
            _mensaje.value = "No se pudo actualizar el cliente."
            return false
        }

        _clienteEnEdicion.value = null
        limpiarErroresEdicion()
        _mensaje.value = "Cliente actualizado: ${actualizado.nombre}"
        return true
    }

    fun eliminarCliente(cliente: Cliente): Boolean {
        val eliminado = clienteRepositorio.eliminar(cliente)
        if (!eliminado) {
            _mensaje.value = "No se pudo eliminar el cliente."
            return false
        }

        if (_clienteEnEdicion.value?.id == cliente.id) {
            cancelarEdicion()
        }
        _mensaje.value = "Cliente eliminado: ${cliente.nombre}"
        return true
    }

    private fun aplicarFiltroYOrden(
        clientes: List<Cliente>,
        filtro: String,
        orden: OrdenClientes
    ): List<Cliente> {
        val consulta: String = filtro.trim()
        val filtrados: List<Cliente> = if (consulta.isEmpty()) {
            clientes
        } else {
            clientes.filter { cliente ->
                cliente.nombre.contains(consulta, ignoreCase = true) ||
                    cliente.zona.contains(consulta, ignoreCase = true)
            }
        }

        val comparador: Comparator<Cliente> = compareBy<Cliente> { it.nombre.lowercase() }
            .thenBy { it.correo.lowercase() }

        return when (orden) {
            OrdenClientes.NOMBRE_ASC -> filtrados.sortedWith(comparador)
            OrdenClientes.NOMBRE_DESC -> filtrados.sortedWith(comparador.reversed())
        }
    }

    private fun limpiarErroresEdicion() {
        _errorNombre.value = null
        _errorContacto.value = null
        _errorCorreo.value = null
        _errorZona.value = null
    }
}
