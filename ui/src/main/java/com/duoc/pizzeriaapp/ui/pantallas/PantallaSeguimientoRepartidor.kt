package com.duoc.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duoc.pizzeriaapp.modelo.Pedido
import com.duoc.pizzeriaapp.repositorio.RepositorioProvider
import com.duoc.pizzeriaapp.ui.viewmodel.SeguimientoViewModel

// Pantalla propia (Activity aparte) con los datos del repartidor asignado.
// La navegación interna de Resumen no interviene aquí.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaSeguimientoRepartidor(
    pedidoId: Int,
    modifier: Modifier = Modifier,
    onVolver: (() -> Unit)? = null,
    onCompartir: (Pedido) -> Unit = {},
    viewModel: SeguimientoViewModel = viewModel {
        SeguimientoViewModel(RepositorioProvider.pedidos, pedidoId)
    }
) {
    val pedido by viewModel.pedido.observeAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Seguimiento del pedido") },
                navigationIcon = {
                    if (onVolver != null) {
                        IconButton(onClick = onVolver) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Volver"
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val pedidoActual = pedido
            if (pedidoActual == null) {
                Text(
                    text = "Pedido no encontrado.",
                    style = MaterialTheme.typography.bodyLarge
                )
            } else {
                TarjetaSeguimiento(pedidoActual, onCompartir)
            }
        }
    }
}

@Composable
private fun TarjetaSeguimiento(pedido: Pedido, onCompartir: (Pedido) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Pedido #${pedido.id}", style = MaterialTheme.typography.titleLarge)
            Text("Cliente: ${pedido.cliente.nombre}", style = MaterialTheme.typography.bodyLarge)
            Text("Estado: ${pedido.estado.descripcion}", style = MaterialTheme.typography.bodyLarge)

            // Un pedido puede no tener repartidor (los demo recién registrados no
            // lo tienen): se informa sin usar aserciones no nulas.
            val repartidor = pedido.repartidor
            if (repartidor != null) {
                Text("Repartidor: ${repartidor.nombre}", style = MaterialTheme.typography.titleMedium)
                Text("Zona: ${repartidor.zona}", style = MaterialTheme.typography.bodyMedium)
                Text("Distancia: ${repartidor.distanciaKm} km", style = MaterialTheme.typography.bodyMedium)
            } else {
                Text("Repartidor: sin asignar", style = MaterialTheme.typography.titleMedium)
                Text("Zona de entrega: ${pedido.cliente.zona}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "La distancia se conoce cuando se despacha el pedido.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }

    Button(
        onClick = { onCompartir(pedido) },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Compartir pedido")
    }
}
