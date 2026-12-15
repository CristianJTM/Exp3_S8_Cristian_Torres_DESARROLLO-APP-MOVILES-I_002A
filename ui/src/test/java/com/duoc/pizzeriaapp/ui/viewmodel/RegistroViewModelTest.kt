package com.duoc.pizzeriaapp.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.duoc.pizzeriaapp.modelo.Bebida
import com.duoc.pizzeriaapp.modelo.Cliente
import com.duoc.pizzeriaapp.modelo.Producto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RegistroViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val producto: Producto = Bebida("Cola", 1990.0)
    private val productoRepositorio = ProductoRepositorioFake(listOf(producto))

    private fun cliente(nombre: String = "Ana"): Cliente =
        Cliente(nombre, "+56 9 5555 1111", "$nombre@demo.com", "Centro")

    private fun crearViewModel(
        clientes: ClienteRepositorioFake = ClienteRepositorioFake(),
        pedidos: PedidoRepositorioFake = PedidoRepositorioFake()
    ): RegistroViewModel =
        RegistroViewModel(clientes, productoRepositorio, pedidos)

    @Test
    fun `registrar cliente valido actualiza lista y mensaje`() {
        val clientes = ClienteRepositorioFake()
        val viewModel = crearViewModel(clientes = clientes)

        val exito = viewModel.registrarCliente(
            "Ana",
            "+56 9 5555 1111",
            "ana@demo.com",
            "Centro"
        )

        assertTrue(exito)
        assertEquals(1, clientes.clientes.value.size)
        assertEquals("Cliente registrado: Ana", viewModel.mensaje.value)
        // El flujo del repositorio actualiza la lista y la selección sin refrescos manuales.
        assertEquals(1, viewModel.clientes.value?.size)
        assertEquals("Ana", viewModel.clienteSeleccionado.value?.nombre)
    }

    @Test
    fun `registrar cliente invalido publica error por campo y no registra`() {
        val clientes = ClienteRepositorioFake()
        val viewModel = crearViewModel(clientes = clientes)

        val exito = viewModel.registrarCliente("", "123", "correo", "")

        assertFalse(exito)
        assertEquals("El nombre es obligatorio.", viewModel.errorNombre.value)
        assertEquals("Teléfono no válido (ej: +56 9 5555 1111).", viewModel.errorContacto.value)
        assertEquals("Correo no válido.", viewModel.errorCorreo.value)
        assertEquals("Selecciona una zona.", viewModel.errorZona.value)
        assertTrue(clientes.clientes.value.isEmpty())
    }

    @Test
    fun `validacion en vivo actualiza y limpia errores por campo`() {
        val viewModel = crearViewModel()

        viewModel.alCambiarNombre("")
        assertEquals("El nombre es obligatorio.", viewModel.errorNombre.value)
        viewModel.alCambiarNombre("Ana")
        assertNull(viewModel.errorNombre.value)

        viewModel.alCambiarContacto("123")
        assertEquals("Teléfono no válido (ej: +56 9 5555 1111).", viewModel.errorContacto.value)
        viewModel.alCambiarContacto("+56 9 5555 1111")
        assertNull(viewModel.errorContacto.value)

        viewModel.alCambiarCorreo("correo")
        assertEquals("Correo no válido.", viewModel.errorCorreo.value)
        viewModel.alCambiarCorreo("ana@demo.com")
        assertNull(viewModel.errorCorreo.value)

        viewModel.alCambiarZona("")
        assertEquals("Selecciona una zona.", viewModel.errorZona.value)
        viewModel.alCambiarZona("Centro")
        assertNull(viewModel.errorZona.value)
    }

    @Test
    fun `carrito agrega incrementa y aplica el rango en el ViewModel`() {
        val viewModel = crearViewModel()

        viewModel.agregarAlCarrito(producto)
        assertEquals(1, viewModel.carrito.value?.first()?.cantidad)

        viewModel.incrementar(producto)
        assertEquals(2, viewModel.carrito.value?.first()?.cantidad)

        viewModel.actualizarCantidad(producto, "999")
        assertEquals(100, viewModel.carrito.value?.first()?.cantidad)

        viewModel.actualizarCantidad(producto, "sin-numero")
        assertEquals(100, viewModel.carrito.value?.first()?.cantidad)
    }

    @Test
    fun `actualizar cantidad devuelve el valor normalizado que queda en el carrito`() {
        val viewModel = crearViewModel()
        viewModel.agregarAlCarrito(producto)
        assertEquals(1, viewModel.carrito.value?.first()?.cantidad)

        // Caso reportado por el reviewer: escribir "0" con cantidad 1.
        // La View usa el retorno para mostrar el valor real del carrito.
        assertEquals(1, viewModel.actualizarCantidad(producto, "0") ?: -1)
        assertEquals(1, viewModel.carrito.value?.first()?.cantidad)

        // Por encima del máximo: el retorno también refleja el tope.
        assertEquals(100, viewModel.actualizarCantidad(producto, "999") ?: -1)
        assertEquals(100, viewModel.carrito.value?.first()?.cantidad)

        // Texto no numérico: no cambia el carrito y no hay valor aplicado.
        assertNull(viewModel.actualizarCantidad(producto, "sin-numero"))
        assertEquals(100, viewModel.carrito.value?.first()?.cantidad)
    }

    @Test
    fun `decrementar en uno quita el producto del carrito`() {
        val viewModel = crearViewModel()
        viewModel.agregarAlCarrito(producto)

        viewModel.decrementar(producto)

        assertTrue(viewModel.carrito.value.isNullOrEmpty())
    }

    @Test
    fun `registrar pedido sin cliente publica mensaje`() {
        val viewModel = crearViewModel()

        viewModel.registrarPedidoActual()

        assertEquals("Primero registra un cliente.", viewModel.mensaje.value)
    }

    @Test
    fun `registrar pedido sin items publica mensaje`() {
        val viewModel = crearViewModel(
            clientes = ClienteRepositorioFake(listOf(cliente()))
        )

        viewModel.registrarPedidoActual()

        assertEquals("Agrega al menos un producto al pedido.", viewModel.mensaje.value)
    }

    @Test
    fun `registrar pedido exitoso limpia carrito y publica`() {
        val pedidos = PedidoRepositorioFake()
        val viewModel = crearViewModel(
            clientes = ClienteRepositorioFake(listOf(cliente())),
            pedidos = pedidos
        )
        viewModel.agregarAlCarrito(producto)

        viewModel.registrarPedidoActual()

        assertEquals(1, pedidos.pedidos.value.size)
        assertTrue(viewModel.carrito.value.isNullOrEmpty())
        assertTrue(viewModel.mensaje.value.orEmpty().startsWith("Pedido #"))
        assertFalse(viewModel.registrando.value ?: true)
    }

    @Test
    fun `registrar pedido con inventario insuficiente conserva carrito`() {
        val pedidos = PedidoRepositorioFake()
        pedidos.inventarioInsuficiente = true
        val viewModel = crearViewModel(
            clientes = ClienteRepositorioFake(listOf(cliente())),
            pedidos = pedidos
        )
        viewModel.agregarAlCarrito(producto)

        viewModel.registrarPedidoActual()

        assertEquals(0, pedidos.pedidos.value.size)
        assertEquals(1, viewModel.carrito.value?.size)
        assertEquals(
            "No se pudo registrar el pedido: inventario insuficiente.",
            viewModel.mensaje.value
        )
    }

    @Test
    fun `seleccionar cliente distinto actualiza el estado`() {
        val primero = cliente("Ana")
        val segundo = cliente("Bruno")
        val viewModel = crearViewModel(
            clientes = ClienteRepositorioFake(listOf(primero, segundo))
        )

        // El flujo inicial elige el último registrado.
        assertEquals(segundo, viewModel.clienteSeleccionado.value)

        viewModel.seleccionarCliente(primero)
        assertEquals(primero, viewModel.clienteSeleccionado.value)
    }

    @Test
    fun `expone las zonas de reparto`() {
        val viewModel = crearViewModel()

        assertEquals(listOf("Centro", "Norte", "Sur"), viewModel.zonas)
        assertNull(viewModel.errorZona.value)
    }
}
