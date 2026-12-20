package com.duoc.pizzeriaapp.ui.pantallas

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.duoc.pizzeriaapp.ui.viewmodel.AutenticacionViewModel
import com.duoc.pizzeriaapp.ui.viewmodel.PasoAutenticacion

// Pantalla de acceso y recuperacion por pregunta de seguridad (sin correo/SMS).
@Composable
fun PantallaAutenticacion(
    viewModel: AutenticacionViewModel,
    modifier: Modifier = Modifier
) {
    val paso by viewModel.paso.observeAsState(PasoAutenticacion.LOGIN)
    val preguntaSeguridad by viewModel.preguntaSeguridad.observeAsState()
    val error by viewModel.error.observeAsState()
    val mensaje by viewModel.mensaje.observeAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Pizzería App", style = MaterialTheme.typography.headlineMedium)

        mensaje?.let { texto ->
            Text(
                text = texto,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        error?.let { texto ->
            Text(
                text = texto,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        AnimatedContent(
            targetState = paso,
            transitionSpec = {
                fadeIn(tween(300)) togetherWith fadeOut(tween(300))
            },
            label = "transicionAutenticacion"
        ) { estado ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (estado) {
                    PasoAutenticacion.LOGIN -> PasoLogin(viewModel)
                    PasoAutenticacion.RECUPERACION_USUARIO -> PasoRecuperacionUsuario(viewModel)
                    PasoAutenticacion.RECUPERACION_PREGUNTA -> PasoPreguntaSeguridad(
                        pregunta = preguntaSeguridad.orEmpty(),
                        viewModel = viewModel
                    )
                    PasoAutenticacion.RECUPERACION_NUEVA_CONTRASENA -> PasoNuevaContrasena(viewModel)
                    PasoAutenticacion.AUTENTICADO -> Unit
                }
            }
        }
    }
}

@Composable
private fun PasoLogin(viewModel: AutenticacionViewModel) {
    var usuario by rememberSaveable { mutableStateOf("") }
    // La contraseña no se guarda en el Bundle de estado guardado.
    var contrasena by remember { mutableStateOf("") }

    Text("Iniciar sesión", style = MaterialTheme.typography.titleLarge)
    OutlinedTextField(
        value = usuario,
        onValueChange = { usuario = it },
        label = { Text("Usuario") },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("campoUsuario")
    )
    OutlinedTextField(
        value = contrasena,
        onValueChange = { contrasena = it },
        label = { Text("Contraseña") },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("campoContrasena")
    )
    Button(
        onClick = { viewModel.iniciarSesion(usuario, contrasena) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("botonIngresar")
    ) {
        Text("Ingresar")
    }
    OutlinedButton(
        onClick = { viewModel.irARecuperacion() },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("botonOlvideContrasena")
    ) {
        Text("Olvidé mi contraseña")
    }
    Text(
        text = "Demo: usuario admin (ver README)",
        style = MaterialTheme.typography.bodySmall
    )
}

@Composable
private fun PasoRecuperacionUsuario(viewModel: AutenticacionViewModel) {
    var usuario by rememberSaveable { mutableStateOf("") }

    Text("Recuperar contraseña", style = MaterialTheme.typography.titleLarge)
    Text("Ingresa tu usuario para mostrar tu pregunta de seguridad.")
    OutlinedTextField(
        value = usuario,
        onValueChange = { usuario = it },
        label = { Text("Usuario") },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("campoUsuarioRecuperacion")
    )
    Button(
        onClick = { viewModel.buscarPreguntaSeguridad(usuario) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("botonBuscarPregunta")
    ) {
        Text("Buscar pregunta")
    }
    OutlinedButton(
        onClick = { viewModel.volverAlPasoAnterior() },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("botonVolverLogin")
    ) {
        Text("Volver al inicio de sesión")
    }
}

@Composable
private fun PasoPreguntaSeguridad(
    pregunta: String,
    viewModel: AutenticacionViewModel
) {
    var respuesta by rememberSaveable { mutableStateOf("") }

    Text("Pregunta de seguridad", style = MaterialTheme.typography.titleLarge)
    Text(pregunta, style = MaterialTheme.typography.bodyLarge)
    OutlinedTextField(
        value = respuesta,
        onValueChange = { respuesta = it },
        label = { Text("Respuesta") },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("campoRespuestaSeguridad")
    )
    Button(
        onClick = { viewModel.confirmarRespuestaSeguridad(respuesta) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("botonConfirmarRespuesta")
    ) {
        Text("Confirmar respuesta")
    }
    OutlinedButton(
        onClick = { viewModel.volverAlPasoAnterior() },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("botonVolverRespuesta")
    ) {
        Text("Volver")
    }
}

@Composable
private fun PasoNuevaContrasena(viewModel: AutenticacionViewModel) {
    // Las contraseñas usan remember para no persistirse en el estado guardado.
    var nueva by remember { mutableStateOf("") }
    var confirmacion by remember { mutableStateOf("") }

    Text("Nueva contraseña", style = MaterialTheme.typography.titleLarge)
    OutlinedTextField(
        value = nueva,
        onValueChange = { nueva = it },
        label = { Text("Nueva contraseña") },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("campoNuevaContrasena")
    )
    OutlinedTextField(
        value = confirmacion,
        onValueChange = { confirmacion = it },
        label = { Text("Confirmar contraseña") },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("campoConfirmarContrasena")
    )
    Button(
        onClick = { viewModel.guardarNuevaContrasena(nueva, confirmacion) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("botonGuardarContrasena")
    ) {
        Text("Guardar contraseña")
    }
    OutlinedButton(
        onClick = { viewModel.volverAlPasoAnterior() },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("botonVolverPregunta")
    ) {
        Text("Volver")
    }
}
