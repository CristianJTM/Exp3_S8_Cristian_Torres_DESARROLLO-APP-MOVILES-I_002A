package com.duoc.pizzeriaapp.servicio

import com.duoc.pizzeriaapp.modelo.Cliente
import com.duoc.pizzeriaapp.modelo.Empleado
import com.duoc.pizzeriaapp.modelo.EstadoPedido
import com.duoc.pizzeriaapp.modelo.ItemPedido
import com.duoc.pizzeriaapp.modelo.Pedido
import com.duoc.pizzeriaapp.modelo.Producto
import com.duoc.pizzeriaapp.modelo.Repartidor
import com.duoc.pizzeriaapp.datos.detallarProducto
import com.duoc.pizzeriaapp.utils.SecuenciaPedidos
import com.duoc.pizzeriaapp.utils.formatearMonto
import com.duoc.pizzeriaapp.utils.normalizarUsuario
import java.time.LocalDate

class Pizzeria(
    val productos: List<Producto>,
    val inventario: Inventario,
    val repartidores: List<Repartidor>
) {
    private val pedidos: MutableList<Pedido> = mutableListOf()
    private val clientes: MutableList<Cliente> = mutableListOf()
    private val empleados: MutableList<Empleado> = mutableListOf()

    fun catalogoComoTexto(): String = buildString {
        appendLine("=== CATÁLOGO DE PIZZAS ===")
        for ((indice, producto) in productos.withIndex()) {
            appendLine("${indice + 1}. ${producto.detallarProducto()}")
        }
    }

    fun registrarCliente(cliente: Cliente): Cliente {
        val existente: Cliente? = clientes.find { it == cliente }

        if (existente != null) {
            return existente
        }

        clientes.add(cliente)
        return cliente
    }

    // Reemplaza al cliente existente por su id estable; false si no existe.
    fun actualizarCliente(cliente: Cliente): Boolean {
        val indice: Int = clientes.indexOfFirst { it.id == cliente.id }
        if (indice < 0) {
            return false
        }

        clientes[indice] = cliente
        return true
    }

    // Quita al cliente de la lista por su id estable.
    fun eliminarCliente(cliente: Cliente): Boolean {
        val indice: Int = clientes.indexOfFirst { it.id == cliente.id }
        if (indice < 0) {
            return false
        }

        clientes.removeAt(indice)
        return true
    }

    // Personal autorizado: se deduplica por usuario normalizado.
    fun registrarEmpleado(empleado: Empleado): Empleado {
        val existente: Empleado? = obtenerEmpleadoPorUsuario(empleado.usuario)
        if (existente != null) {
            return existente
        }

        empleados.add(empleado)
        return empleado
    }

    fun listarEmpleados(): List<Empleado> = empleados.toList()

    fun obtenerEmpleadoPorUsuario(usuario: String): Empleado? {
        val normalizado: String = normalizarUsuario(usuario)
        return empleados.firstOrNull { it.usuario == normalizado }
    }

    fun restablecerContrasenaEmpleado(usuario: String, nuevaContrasena: String): Boolean {
        val empleado: Empleado = obtenerEmpleadoPorUsuario(usuario) ?: return false
        empleado.restablecerContrasena(nuevaContrasena)
        return true
    }

    // Devuelve null cuando no se pudo registrar; el motivo se consulta con verificarDisponibilidad.
    fun registrarPedido(cliente: Cliente, items: List<ItemPedido>, notas: String?): Pedido? {
        if (items.isEmpty()) {
            return null
        }

        val faltantes: Map<String, Int> = verificarDisponibilidad(items)

        return when {
            faltantes.isNotEmpty() -> null
            else -> {
                inventario.actualizarInventario(items)
                crearYRegistrarPedido(cliente, items, notas)
            }
        }
    }

    fun verificarDisponibilidad(items: List<ItemPedido>): Map<String, Int> {
        return inventario.ingredientesFaltantes(items)
    }

    fun describirFaltantes(faltantes: Map<String, Int>): String = buildString {
        appendLine("No hay ingredientes suficientes para preparar el pedido:")
        for ((ingrediente, cantidad) in faltantes) {
            appendLine("- $ingrediente: faltan $cantidad unidades.")
        }
        appendLine("Pasos para reabastecer:")
        appendLine("1. Revisar el ingrediente faltante.")
        appendLine("2. Registrar la compra o entrada al inventario.")
        appendLine("3. Reponerlo desde la opción de inventario.")
        appendLine("4. Verificar nuevamente la disponibilidad.")
    }

    private fun crearYRegistrarPedido(cliente: Cliente, items: List<ItemPedido>, notas: String?): Pedido {
        val fecha: LocalDate = LocalDate.now()
        val pedido: Pedido = Pedido(
            id = SecuenciaPedidos.siguiente(),
            cliente = cliente,
            itemsIniciales = items,
            notas = notas,
            fecha = fecha
        )
        pedidos.add(pedido)
        return pedido
    }

    fun asignarRepartidor(pedido: Pedido): Repartidor? {
        return when (pedido.estado) {
            EstadoPedido.EN_CAMINO -> null
            EstadoPedido.EN_PREPARACION -> null
            EstadoPedido.ENVIADO -> null
            EstadoPedido.CANCELADO -> null
            EstadoPedido.LISTO -> {
                val repartidor: Repartidor? = repartidores
                    .filter { it.zona == pedido.cliente.zona && it.disponible }
                    .minByOrNull { it.distanciaKm }

                repartidor?.let { it.entregarPedido(pedido) }
                repartidor
            }
        }
    }

    // Marca el pedido como enviado cuando la transición es válida.
    fun marcarEnviado(pedido: Pedido): Boolean = pedido.cambiarEstado(EstadoPedido.ENVIADO)

    // Cancelación lógica: conserva el pedido en el historial con estado CANCELADO.
    fun cancelarPedido(pedido: Pedido): Boolean = pedido.cambiarEstado(EstadoPedido.CANCELADO)

    fun listarPedidos(): List<Pedido> = pedidos.toList()

    // Espejo de listarPedidos: expone los clientes registrados para la UI.
    fun listarClientes(): List<Cliente> = clientes.toList()

    fun obtenerPedido(indice: Int): Pedido? = pedidos.getOrNull(indice)

    fun generarReporte(): String {
        val pedidosDelDia: Array<Pedido> = pedidos.toTypedArray()

        if (pedidosDelDia.isEmpty()) {
            return "No hay pedidos registrados hoy."
        }

        val listosOCamino: List<Pedido> = pedidosDelDia.filter {
            it.estado == EstadoPedido.LISTO ||
                it.estado == EstadoPedido.EN_CAMINO
        }
        val enviados: List<Pedido> = pedidosDelDia.filter {
            it.estado == EstadoPedido.ENVIADO
        }
        val pendientes: List<Pedido> = pedidosDelDia.filter {
            it.estado == EstadoPedido.EN_PREPARACION
        }

        return buildString {
            appendLine("============================================================")
            appendLine("                 REPORTE DEL DÍA")
            appendLine("============================================================")

            for (pedido in pedidosDelDia) {
                val detallePizzas: String = pedido.items.joinToString { "${it.producto.nombre} x${it.cantidad}" }
                appendLine(
                    "Pedido #${pedido.id} | Cliente: ${pedido.cliente.nombre} | " +
                        "Pizzas: $detallePizzas | " +
                        "Total: \$${formatearMonto(pedido.calcularTotal())} | " +
                        "Estado: ${pedido.estado.descripcion}"
                )
            }

            appendLine("------------------------------------------------------------")
            appendLine("Pedidos listos o en camino: ${listosOCamino.size}")
            for (pedido in listosOCamino) {
                appendLine("  #${pedido.id} - ${pedido.cliente.nombre} - ${pedido.estado.descripcion}")
            }

            appendLine("Pedidos enviados: ${enviados.size}")
            for (pedido in enviados) {
                appendLine("  #${pedido.id} - ${pedido.cliente.nombre} - ${pedido.estado.descripcion}")
            }

            appendLine("Pedidos pendientes: ${pendientes.size}")
            for (pedido in pendientes) {
                appendLine("  #${pedido.id} - ${pedido.cliente.nombre} - ${pedido.estado.descripcion}")
            }
            appendLine("============================================================")
        }
    }
}
