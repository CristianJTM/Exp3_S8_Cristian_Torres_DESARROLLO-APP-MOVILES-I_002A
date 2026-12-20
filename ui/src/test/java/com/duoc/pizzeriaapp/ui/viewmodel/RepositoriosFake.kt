package com.duoc.pizzeriaapp.ui.viewmodel

import com.duoc.pizzeriaapp.modelo.Cliente
import com.duoc.pizzeriaapp.modelo.Empleado
import com.duoc.pizzeriaapp.modelo.EstadoPedido
import com.duoc.pizzeriaapp.modelo.ItemPedido
import com.duoc.pizzeriaapp.modelo.Pedido
import com.duoc.pizzeriaapp.modelo.Producto
import com.duoc.pizzeriaapp.repositorio.ClienteRepositorio
import com.duoc.pizzeriaapp.repositorio.EmpleadoRepositorio
import com.duoc.pizzeriaapp.repositorio.PedidoRepositorio
import com.duoc.pizzeriaapp.repositorio.ProductoRepositorio
import com.duoc.pizzeriaapp.utils.normalizarUsuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Fakes en memoria para probar los ViewModels sin la fuente real de :datos.
// Publican su estado como StateFlow, igual que los repositorios reales.
class ClienteRepositorioFake(
    iniciales: List<Cliente> = emptyList()
) : ClienteRepositorio {

    private val clientesInternos: MutableList<Cliente> = iniciales.toMutableList()
    private val _clientes = MutableStateFlow(iniciales.toList())

    override val clientes: StateFlow<List<Cliente>> = _clientes.asStateFlow()

    override fun registrar(cliente: Cliente): Cliente {
        val existente = clientesInternos.find { it == cliente }
        if (existente != null) {
            return existente
        }
        clientesInternos.add(cliente)
        _clientes.value = clientesInternos.toList()
        return cliente
    }

    override fun actualizar(cliente: Cliente): Boolean {
        val indice = clientesInternos.indexOfFirst { it.id == cliente.id }
        if (indice < 0) {
            return false
        }
        clientesInternos[indice] = cliente
        _clientes.value = clientesInternos.toList()
        return true
    }

    override fun eliminar(cliente: Cliente): Boolean {
        val indice = clientesInternos.indexOfFirst { it.id == cliente.id }
        if (indice < 0) {
            return false
        }
        clientesInternos.removeAt(indice)
        _clientes.value = clientesInternos.toList()
        return true
    }
}

class ProductoRepositorioFake(
    productos: List<Producto> = emptyList()
) : ProductoRepositorio {

    private val _productos = MutableStateFlow(productos.toList())
    override val productos: StateFlow<List<Producto>> = _productos.asStateFlow()

    // Simula una nueva emisión del repositorio en los tests.
    fun publicar(nuevos: List<Producto>) {
        _productos.value = nuevos.toList()
    }
}

class PedidoRepositorioFake(
    iniciales: List<Pedido> = emptyList()
) : PedidoRepositorio {

    private val pedidosInternos: MutableList<Pedido> = iniciales.toMutableList()
    private var siguienteId: Int = (iniciales.maxOfOrNull { it.id } ?: 0) + 1
    private val _pedidos = MutableStateFlow(instantanea())

    override val pedidos: StateFlow<List<Pedido>> = _pedidos.asStateFlow()

    // Permite simular el caso de inventario insuficiente.
    var inventarioInsuficiente: Boolean = false

    override fun registrar(cliente: Cliente, items: List<ItemPedido>, notas: String?): Pedido? {
        if (inventarioInsuficiente || items.isEmpty()) {
            return null
        }
        val pedido = Pedido(
            id = siguienteId++,
            cliente = cliente,
            itemsIniciales = items,
            notas = notas
        )
        pedidosInternos.add(pedido)
        _pedidos.value = instantanea()
        return pedido
    }

    override fun marcarEnviado(pedido: Pedido): Boolean {
        // La UI trabaja con copias del flujo: se resuelve la instancia canónica por id.
        val canonico = pedidosInternos.firstOrNull { it.id == pedido.id } ?: return false
        val actualizado = canonico.cambiarEstado(EstadoPedido.ENVIADO)
        if (actualizado) {
            _pedidos.value = instantanea()
        }
        return actualizado
    }

    override fun eliminar(pedido: Pedido): Boolean {
        val canonico = pedidosInternos.firstOrNull { it.id == pedido.id } ?: return false
        val cancelado = canonico.cambiarEstado(EstadoPedido.CANCELADO)
        if (cancelado) {
            _pedidos.value = instantanea()
        }
        return cancelado
    }

    // Copia cada pedido para que StateFlow detecte el cambio de estado.
    private fun instantanea(): List<Pedido> = pedidosInternos.map { pedido ->
        Pedido(
            id = pedido.id,
            cliente = pedido.cliente,
            itemsIniciales = pedido.items,
            notas = pedido.notas,
            estado = pedido.estado,
            repartidor = pedido.repartidor,
            fecha = pedido.fecha
        )
    }
}

// Fake en memoria del personal autorizado para los tests de autenticación.
class EmpleadoRepositorioFake(
    iniciales: List<Empleado> = emptyList()
) : EmpleadoRepositorio {

    private val empleadosInternos: MutableList<Empleado> = iniciales.toMutableList()

    override fun autenticar(usuario: String, contrasena: String): Empleado? {
        val empleado = obtenerPorUsuario(usuario) ?: return null
        return if (empleado.verificarContrasena(contrasena)) empleado else null
    }

    override fun obtenerPorUsuario(usuario: String): Empleado? {
        val normalizado = normalizarUsuario(usuario)
        return empleadosInternos.firstOrNull { it.usuario == normalizado }
    }

    override fun restablecerContrasena(usuario: String, nuevaContrasena: String): Boolean {
        val empleado = obtenerPorUsuario(usuario) ?: return false
        empleado.restablecerContrasena(nuevaContrasena)
        return true
    }
}
