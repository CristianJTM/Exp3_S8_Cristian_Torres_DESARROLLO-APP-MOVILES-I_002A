package com.duoc.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.duoc.pizzeriaapp.ui.componentes.ZonaDropdown
import com.duoc.pizzeriaapp.ui.viewmodel.RegistroViewModel

// Formulario de registro de cliente con validación por campo.
@Composable
internal fun FormularioCliente(viewModel: RegistroViewModel) {
    val errorNombre by viewModel.errorNombre.observeAsState()
    val errorContacto by viewModel.errorContacto.observeAsState()
    val errorCorreo by viewModel.errorCorreo.observeAsState()
    val errorZona by viewModel.errorZona.observeAsState()

    var nombre by rememberSaveable { mutableStateOf("") }
    var contacto by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var zona by rememberSaveable { mutableStateOf("") }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Registrar cliente", style = MaterialTheme.typography.titleMedium)

            OutlinedTextField(
                value = nombre,
                onValueChange = {
                    nombre = it
                    viewModel.alCambiarNombre(it)
                },
                label = { Text("Nombre") },
                isError = errorNombre != null,
                supportingText = if (errorNombre != null) ({ Text(errorNombre.orEmpty()) }) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("campoNombre")
            )
            OutlinedTextField(
                value = contacto,
                onValueChange = {
                    contacto = it
                    viewModel.alCambiarContacto(it)
                },
                label = { Text("Teléfono (+56 9 5555 1111)") },
                isError = errorContacto != null,
                supportingText = if (errorContacto != null) ({ Text(errorContacto.orEmpty()) }) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("campoContacto")
            )
            OutlinedTextField(
                value = correo,
                onValueChange = {
                    correo = it
                    viewModel.alCambiarCorreo(it)
                },
                label = { Text("Correo") },
                isError = errorCorreo != null,
                supportingText = if (errorCorreo != null) ({ Text(errorCorreo.orEmpty()) }) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("campoCorreo")
            )

            ZonaDropdown(
                zonas = viewModel.zonas,
                zona = zona,
                error = errorZona,
                onZonaSeleccionada = {
                    zona = it
                    viewModel.alCambiarZona(it)
                }
            )

            Button(
                onClick = {
                    val exito = viewModel.registrarCliente(nombre, contacto, correo, zona)
                    if (exito) {
                        nombre = ""
                        contacto = ""
                        correo = ""
                        zona = ""
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("botonRegistrarCliente")
            ) {
                Text("Registrar cliente")
            }
        }
    }
}
