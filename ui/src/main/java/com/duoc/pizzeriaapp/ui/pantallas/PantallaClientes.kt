package com.duoc.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duoc.pizzeriaapp.modelo.Cliente
import com.duoc.pizzeriaapp.repositorio.RepositorioProvider
import com.duoc.pizzeriaapp.ui.componentes.ZonaDropdown
import com.duoc.pizzeriaapp.ui.viewmodel.ClientesViewModel
import com.duoc.pizzeriaapp.ui.viewmodel.OrdenClientes

// Lista de clientes con filtro, orden, edicion y eliminacion.
@Composable
fun PantallaClientes(
    modifier: Modifier = Modifier,
    clientesViewModel: ClientesViewModel = viewModel {
        ClientesViewModel(RepositorioProvider.clientes)
    }
) {
    val clientes by clientesViewModel.clientes.observeAsState(emptyList())
    val clientesFiltrados by clientesViewModel.clientesFiltrados.observeAsState(emptyList())
    val filtro by clientesViewModel.filtro.observeAsState("")
    val orden by clientesViewModel.orden.observeAsState(OrdenClientes.NOMBRE_ASC)
    val clienteEnEdicion by clientesViewModel.clienteEnEdicion.observeAsState()
    val mensaje by clientesViewModel.mensaje.observeAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = filtro,
            onValueChange = { clientesViewModel.cambiarFiltro(it) },
            label = { Text("Buscar por nombre o zona") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("campoFiltroClientes")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Ordenar:", style = MaterialTheme.typography.bodyMedium)
            OrdenClientes.entries.forEach { opcion ->
                Button(
                    onClick = { clientesViewModel.cambiarOrden(opcion) },
                    enabled = opcion != orden,
                    modifier = Modifier.testTag("botonOrden${opcion.name}")
                ) {
                    Text(opcion.etiqueta)
                }
            }
        }

        mensaje?.let { texto ->
            Text(
                text = texto,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        clienteEnEdicion?.let { cliente ->
            FormularioEdicionCliente(
                cliente = cliente,
                viewModel = clientesViewModel
            )
        }

        when {
            clientes.isEmpty() -> {
                Text(
                    text = "No hay clientes registrados.",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            clientesFiltrados.isEmpty() -> {
                Text(
                    text = "No hay clientes que coincidan con el filtro.",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(clientesFiltrados, key = { it.id }) { cliente ->
                        TarjetaCliente(
                            cliente = cliente,
                            onEditar = { clientesViewModel.iniciarEdicion(cliente) },
                            onEliminar = { clientesViewModel.eliminarCliente(cliente) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FormularioEdicionCliente(
    cliente: Cliente,
    viewModel: ClientesViewModel
) {
    val errorNombre by viewModel.errorNombre.observeAsState()
    val errorContacto by viewModel.errorContacto.observeAsState()
    val errorCorreo by viewModel.errorCorreo.observeAsState()
    val errorZona by viewModel.errorZona.observeAsState()

    var nombre by rememberSaveable(cliente.id) { mutableStateOf(cliente.nombre) }
    var contacto by rememberSaveable(cliente.id) { mutableStateOf(cliente.contacto) }
    var correo by rememberSaveable(cliente.id) { mutableStateOf(cliente.correo) }
    var zona by rememberSaveable(cliente.id) { mutableStateOf(cliente.zona) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Editar cliente", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("Nombre") },
                isError = errorNombre != null,
                supportingText = if (errorNombre != null) ({ Text(errorNombre.orEmpty()) }) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("campoEdicionNombre")
            )
            OutlinedTextField(
                value = contacto,
                onValueChange = { contacto = it },
                label = { Text("Teléfono (+56 9 5555 1111)") },
                isError = errorContacto != null,
                supportingText = if (errorContacto != null) ({ Text(errorContacto.orEmpty()) }) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("campoEdicionContacto")
            )
            OutlinedTextField(
                value = correo,
                onValueChange = { correo = it },
                label = { Text("Correo") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                isError = errorCorreo != null,
                supportingText = if (errorCorreo != null) ({ Text(errorCorreo.orEmpty()) }) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("campoEdicionCorreo")
            )
            ZonaDropdown(
                zonas = viewModel.zonas,
                zona = zona,
                error = errorZona,
                onZonaSeleccionada = { zona = it }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        viewModel.guardarEdicion(nombre, contacto, correo, zona)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("botonGuardarEdicionCliente")
                ) {
                    Text("Guardar cambios")
                }
                OutlinedButton(
                    onClick = { viewModel.cancelarEdicion() },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("botonCancelarEdicionCliente")
                ) {
                    Text("Cancelar")
                }
            }
        }
    }
}

@Composable
private fun TarjetaCliente(
    cliente: Cliente,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(cliente.nombre, style = MaterialTheme.typography.titleMedium)
            Text("Zona: ${cliente.zona}", style = MaterialTheme.typography.bodyMedium)
            Text("Correo: ${cliente.correo}", style = MaterialTheme.typography.bodySmall)
            Text("Teléfono: ${cliente.contacto}", style = MaterialTheme.typography.bodySmall)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEditar,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("botonEditarCliente-${cliente.id}")
                ) {
                    Text("Editar")
                }
                OutlinedButton(
                    onClick = onEliminar,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("botonEliminarCliente-${cliente.id}")
                ) {
                    Text("Eliminar")
                }
            }
        }
    }
}
