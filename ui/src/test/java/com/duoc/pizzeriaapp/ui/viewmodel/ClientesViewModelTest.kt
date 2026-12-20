package com.duoc.pizzeriaapp.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.duoc.pizzeriaapp.modelo.Cliente
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ClientesViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `publica y refresca la lista de clientes desde el flujo`() {
        val cliente = Cliente("Ana", "+56 9 5555 1111", "ana@demo.com", "Centro")
        val repositorio = ClienteRepositorioFake(listOf(cliente))
        val viewModel = ClientesViewModel(repositorio)
        assertEquals(1, viewModel.clientes.value?.size)

        repositorio.registrar(
            Cliente("Bruno", "+56 9 5555 2222", "bruno@demo.com", "Norte")
        )

        assertEquals(2, viewModel.clientes.value?.size)
        assertEquals("Bruno", viewModel.clientes.value?.last()?.nombre)
    }

    @Test
    fun `editar cliente valido actualiza repositorio y cierra edicion`() {
        val original = Cliente("Ana", "+56 9 5555 1111", "ana@demo.com", "Centro")
        val repositorio = ClienteRepositorioFake(listOf(original))
        val viewModel = ClientesViewModel(repositorio)

        viewModel.iniciarEdicion(original)
        val exito = viewModel.guardarEdicion(
            nombre = "Ana Editada",
            contacto = "+56 9 5555 2222",
            correo = "ana.editada@demo.com",
            zona = "Sur"
        )

        assertTrue(exito)
        val actualizado = repositorio.clientes.value.single()
        assertEquals("Ana Editada", actualizado.nombre)
        assertEquals("+56 (9) 5555-2222", actualizado.contacto)
        assertEquals("ana.editada@demo.com", actualizado.correo)
        assertEquals("Sur", actualizado.zona)
        assertEquals(original.id, actualizado.id)
        assertEquals(null, viewModel.clienteEnEdicion.value)
        assertEquals("Cliente actualizado: Ana Editada", viewModel.mensaje.value)
    }

    @Test
    fun `editar cliente invalido expone errores y no modifica`() {
        val original = Cliente("Ana", "+56 9 5555 1111", "ana@demo.com", "Centro")
        val repositorio = ClienteRepositorioFake(listOf(original))
        val viewModel = ClientesViewModel(repositorio)

        viewModel.iniciarEdicion(original)
        val exito = viewModel.guardarEdicion("", "123", "correo", "")

        assertFalse(exito)
        assertEquals("El nombre es obligatorio.", viewModel.errorNombre.value)
        assertEquals("Teléfono no válido (ej: +56 9 5555 1111).", viewModel.errorContacto.value)
        assertEquals("Correo no válido.", viewModel.errorCorreo.value)
        assertEquals("Selecciona una zona.", viewModel.errorZona.value)
        assertEquals("Ana", repositorio.clientes.value.single().nombre)
        assertEquals(original, viewModel.clienteEnEdicion.value)

        viewModel.cancelarEdicion()
        assertEquals(null, viewModel.clienteEnEdicion.value)
    }

    @Test
    fun `eliminar cliente actualiza lista y publica mensaje`() {
        val cliente = Cliente("Ana", "+56 9 5555 1111", "ana@demo.com", "Centro")
        val repositorio = ClienteRepositorioFake(listOf(cliente))
        val viewModel = ClientesViewModel(repositorio)

        assertTrue(viewModel.eliminarCliente(cliente))

        assertTrue(repositorio.clientes.value.isEmpty())
        assertTrue(viewModel.clientes.value.isNullOrEmpty())
        assertTrue(viewModel.clientesFiltrados.value.isNullOrEmpty())
        assertEquals("Cliente eliminado: Ana", viewModel.mensaje.value)

        assertFalse(viewModel.eliminarCliente(cliente))
        assertEquals("No se pudo eliminar el cliente.", viewModel.mensaje.value)
    }

    @Test
    fun `filtra por nombre o zona y ordena alfabeticamente en ambos sentidos`() {
        val repositorio = ClienteRepositorioFake(
            listOf(
                Cliente("Carla", "+56 9 5555 1111", "carla@demo.com", "Sur"),
                Cliente("ana", "+56 9 5555 2222", "ana@demo.com", "Centro"),
                Cliente("Bruno", "+56 9 5555 3333", "bruno@demo.com", "Norte")
            )
        )
        val viewModel = ClientesViewModel(repositorio)

        assertEquals(listOf("ana", "Bruno", "Carla"), viewModel.clientesFiltrados.value?.map { it.nombre })

        viewModel.cambiarFiltro("cen")
        assertEquals(listOf("ana"), viewModel.clientesFiltrados.value?.map { it.nombre })
        assertEquals("cen", viewModel.filtro.value)

        viewModel.cambiarFiltro("BRU")
        assertEquals(listOf("Bruno"), viewModel.clientesFiltrados.value?.map { it.nombre })

        viewModel.cambiarFiltro("")
        viewModel.cambiarOrden(OrdenClientes.NOMBRE_DESC)
        assertEquals(listOf("Carla", "Bruno", "ana"), viewModel.clientesFiltrados.value?.map { it.nombre })
        assertEquals(OrdenClientes.NOMBRE_DESC, viewModel.orden.value)
    }
}
