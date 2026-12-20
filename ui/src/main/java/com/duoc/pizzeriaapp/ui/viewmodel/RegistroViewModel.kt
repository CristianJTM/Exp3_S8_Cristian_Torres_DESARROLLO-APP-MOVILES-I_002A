package com.duoc.pizzeriaapp.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duoc.pizzeriaapp.modelo.Cliente
import com.duoc.pizzeriaapp.modelo.ItemPedido
import com.duoc.pizzeriaapp.modelo.Producto
import com.duoc.pizzeriaapp.repositorio.ClienteRepositorio
import com.duoc.pizzeriaapp.repositorio.PedidoRepositorio
import com.duoc.pizzeriaapp.repositorio.ProductoRepositorio
import com.duoc.pizzeriaapp.utils.RANGO_CANTIDAD_PERMITIDA
import com.duoc.pizzeriaapp.utils.normalizarTelefono
import com.duoc.pizzeriaapp.utils.validarCorreo
import com.duoc.pizzeriaapp.utils.validarTextoObligatorio
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

// Formularios de cliente y pedido/carrito: una sola responsabilidad de registro.
class RegistroViewModel(
    private val clienteRepositorio: ClienteRepositorio,
    private val productoRepositorio: ProductoRepositorio,
    private val pedidoRepositorio: PedidoRepositorio
) : ViewModel() {

    private val _mensaje = MutableLiveData<String?>(null)

    // Errores por campo del formulario de cliente (null = campo válido).
    private val _errorNombre = MutableLiveData<String?>(null)
    private val _errorContacto = MutableLiveData<String?>(null)
    private val _errorCorreo = MutableLiveData<String?>(null)
    private val _errorZona = MutableLiveData<String?>(null)

    // Carrito del pedido en construcción (sobrevive a la rotación).
    private val _carrito = MutableLiveData<List<ItemPedido>>(emptyList())

    // Lista de clientes y cliente elegido para el pedido en curso.
    private val _clientes = MutableLiveData<List<Cliente>>(emptyList())
    private val _clienteSeleccionado = MutableLiveData<Cliente?>(null)

    // Evita registrar dos veces el mismo pedido mientras se procesa.
    private val _registrando = MutableLiveData(false)

    val mensaje: LiveData<String?> = _mensaje
    val errorNombre: LiveData<String?> = _errorNombre
    val errorContacto: LiveData<String?> = _errorContacto
    val errorCorreo: LiveData<String?> = _errorCorreo
    val errorZona: LiveData<String?> = _errorZona
    val carrito: LiveData<List<ItemPedido>> = _carrito
    val clientes: LiveData<List<Cliente>> = _clientes
    val clienteSeleccionado: LiveData<Cliente?> = _clienteSeleccionado
    val registrando: LiveData<Boolean> = _registrando

    // Zonas de reparto válidas para el formulario.
    val zonas: List<String> = listOf("Centro", "Norte", "Sur")

    // Catálogo estático: se toma la instantánea inicial del flujo.
    val productos: List<Producto> = productoRepositorio.productos.value

    init {
        // Observa la lista de clientes: el repositorio notifica altas y la
        // selección se mantiene válida sin refrescos manuales.
        viewModelScope.launch {
            clienteRepositorio.clientes.collect { actuales ->
                _clientes.value = actuales
                val seleccionado = _clienteSeleccionado.value
                // Si el elegido se edita o elimina, equals deja de coincidir y
                // se re-selecciona el ultimo cliente de la lista (riesgo aceptado).
                if (seleccionado == null || actuales.none { it == seleccionado }) {
                    _clienteSeleccionado.value = actuales.lastOrNull()
                }
            }
        }
    }

    // Elige el cliente que hará el pedido.
    fun seleccionarCliente(cliente: Cliente) {
        _clienteSeleccionado.value = cliente
    }

    // Valida cada campo por separado y solo registra cuando todo es válido.
    // Devuelve true cuando el cliente se registra (la UI limpia el formulario).
    fun registrarCliente(nombre: String, contacto: String, correo: String, zona: String): Boolean {
        val nombreValido = validarCampoNombre(nombre)
        val telefonoValido = validarCampoContacto(contacto)
        val correoValido = validarCampoCorreo(correo)
        val zonaValida = validarCampoZona(zona)

        if (nombreValido == null || telefonoValido == null || correoValido == null || zonaValida == null) {
            return false
        }

        val cliente = Cliente(nombreValido, telefonoValido, correoValido, zonaValida)
        clienteRepositorio.registrar(cliente)
        _mensaje.value = "Cliente registrado: ${cliente.nombre}"
        return true
    }

    // Validación en vivo: cada campo actualiza su error apenas se edita.
    fun alCambiarNombre(nombre: String) {
        validarCampoNombre(nombre)
    }

    fun alCambiarContacto(contacto: String) {
        validarCampoContacto(contacto)
    }

    fun alCambiarCorreo(correo: String) {
        validarCampoCorreo(correo)
    }

    fun alCambiarZona(zona: String) {
        validarCampoZona(zona)
    }

    private fun validarCampoNombre(nombre: String): String? {
        val valido = validarTextoObligatorio(nombre)
        _errorNombre.value = if (valido == null) "El nombre es obligatorio." else null
        return valido
    }

    private fun validarCampoContacto(contacto: String): String? {
        val valido = normalizarTelefono(contacto)
        _errorContacto.value = if (valido == null) "Teléfono no válido (ej: +56 9 5555 1111)." else null
        return valido
    }

    private fun validarCampoCorreo(correo: String): String? {
        val valido = validarCorreo(correo)
        _errorCorreo.value = if (valido == null) "Correo no válido." else null
        return valido
    }

    private fun validarCampoZona(zona: String): String? {
        val valido = validarTextoObligatorio(zona)
        _errorZona.value = if (valido == null) "Selecciona una zona." else null
        return valido
    }

    // Agrega un producto al carrito; si ya existe, suma una unidad.
    fun agregarAlCarrito(producto: Producto) {
        val actuales = _carrito.value.orEmpty()
        val yaExiste = actuales.any { it.producto == producto }
        _carrito.value = if (yaExiste) {
            actuales.map {
                if (it.producto == producto) it.copy(cantidad = incrementada(it.cantidad)) else it
            }
        } else {
            actuales + ItemPedido(producto, RANGO_CANTIDAD_PERMITIDA.first)
        }
    }

    fun incrementar(producto: Producto) {
        _carrito.value = _carrito.value.orEmpty().map {
            if (it.producto == producto) it.copy(cantidad = incrementada(it.cantidad)) else it
        }
    }

    // Si la cantidad es 1, el producto se quita de la lista.
    fun decrementar(producto: Producto) {
        _carrito.value = _carrito.value.orEmpty().mapNotNull {
            when {
                it.producto != producto -> it
                it.cantidad > RANGO_CANTIDAD_PERMITIDA.first -> it.copy(cantidad = it.cantidad - 1)
                else -> null
            }
        }
    }

    // Edición directa de la cantidad: parsea y ajusta al rango permitido.
    // Es la única fuente de verdad del rango: devuelve la cantidad que quedó
    // en el carrito (o null si el texto no es un número) para que la UI muestre
    // siempre el valor real, incluso cuando el texto escrito se normaliza.
    fun actualizarCantidad(producto: Producto, texto: String): Int? {
        val numero = texto.trim().toIntOrNull() ?: return null
        val cantidad = numero.coerceIn(RANGO_CANTIDAD_PERMITIDA.first, RANGO_CANTIDAD_PERMITIDA.last)
        val actualizado = _carrito.value.orEmpty().map {
            if (it.producto == producto) it.copy(cantidad = cantidad) else it
        }
        _carrito.value = actualizado
        return actualizado.firstOrNull { it.producto == producto }?.cantidad
    }

    // Registra todos los ítems del carrito como un único pedido del cliente elegido.
    // El flag registrando evita duplicados por doble toque.
    fun registrarPedidoActual() {
        if (_registrando.value == true) {
            return
        }

        val cliente = _clienteSeleccionado.value ?: clienteRepositorio.clientes.value.lastOrNull()
        if (cliente == null) {
            _mensaje.value = "Primero registra un cliente."
            return
        }
        val items = _carrito.value.orEmpty()
        if (items.isEmpty()) {
            _mensaje.value = "Agrega al menos un producto al pedido."
            return
        }

        _registrando.value = true
        viewModelScope.launch {
            try {
                val pedido = pedidoRepositorio.registrar(cliente, items, "Pedido desde la app")
                if (pedido == null) {
                    _mensaje.value = "No se pudo registrar el pedido: inventario insuficiente."
                } else {
                    _carrito.value = emptyList()
                    _mensaje.value = "Pedido #${pedido.id} registrado para ${cliente.nombre}."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _mensaje.value = "Error al registrar el pedido."
            } finally {
                _registrando.value = false
            }
        }
    }

    private fun incrementada(cantidad: Int): Int =
        (cantidad + 1).coerceAtMost(RANGO_CANTIDAD_PERMITIDA.last)
}
