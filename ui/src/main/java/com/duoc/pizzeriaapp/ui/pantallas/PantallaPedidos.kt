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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duoc.pizzeriaapp.modelo.Pedido
import com.duoc.pizzeriaapp.repositorio.RepositorioProvider
import com.duoc.pizzeriaapp.ui.viewmodel.PedidosViewModel
import com.duoc.pizzeriaapp.utils.formatearMonto

// Pedidos activos arriba y enviados (historial) abajo.
// Los Intents los construye :app: la pantalla solo avisa qué pedido abrir/compartir.
@Composable
fun PantallaPedidos(
    modifier: Modifier = Modifier,
    pedidosViewModel: PedidosViewModel = viewModel {
        PedidosViewModel(RepositorioProvider.pedidos)
    },
    onVerSeguimiento: (Int) -> Unit = {},
    onCompartir: (Pedido) -> Unit = {}
) {
    val activos by pedidosViewModel.pedidosActivos.observeAsState(emptyList())
    val enviados by pedidosViewModel.pedidosEnviados.observeAsState(emptyList())
    val mensaje by pedidosViewModel.mensaje.observeAsState()

    // Limpia el mensaje de la visita anterior; la lista llega por el flujo
    // del repositorio y no requiere refresco manual.
    LaunchedEffect(Unit) { pedidosViewModel.alEntrar() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        mensaje?.let { texto ->
            Text(
                text = texto,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        if (activos.isEmpty() && enviados.isEmpty()) {
            Text(
                text = "No hay pedidos registrados.",
                style = MaterialTheme.typography.bodyLarge
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (activos.isNotEmpty()) {
                    item { Text("Activos", style = MaterialTheme.typography.titleMedium) }
                    items(activos) { pedido ->
                        TarjetaPedido(
                            pedido = pedido,
                            onMarcarEnviado = { pedidosViewModel.marcarEnviado(pedido) },
                            puedeMarcarEnviado = pedidosViewModel.puedeMarcarEnviado(pedido),
                            onVerSeguimiento = { onVerSeguimiento(pedido.id) },
                            onCompartir = { onCompartir(pedido) }
                        )
                    }
                }

                if (enviados.isNotEmpty()) {
                    item { Text("Enviados", style = MaterialTheme.typography.titleMedium) }
                    items(enviados) { pedido ->
                        TarjetaPedido(
                            pedido = pedido,
                            onMarcarEnviado = null,
                            puedeMarcarEnviado = false,
                            onVerSeguimiento = { onVerSeguimiento(pedido.id) },
                            onCompartir = { onCompartir(pedido) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaPedido(
    pedido: Pedido,
    onMarcarEnviado: (() -> Unit)?,
    puedeMarcarEnviado: Boolean,
    onVerSeguimiento: (() -> Unit)?,
    onCompartir: (() -> Unit)?
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Pedido #${pedido.id}", style = MaterialTheme.typography.titleMedium)
            Text("Cliente: ${pedido.cliente.nombre}", style = MaterialTheme.typography.bodyMedium)
            Text("Estado: ${pedido.estado.descripcion}", style = MaterialTheme.typography.bodyMedium)
            Text("Fecha: ${pedido.fecha}", style = MaterialTheme.typography.bodySmall)
            Text(
                text = "Total: \$${formatearMonto(pedido.calcularTotal())}",
                style = MaterialTheme.typography.bodyMedium
            )

            // Acciones de Intent: seguimiento (explícito) y compartir (implícito).
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onVerSeguimiento != null) {
                    OutlinedButton(
                        onClick = onVerSeguimiento,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Seguimiento")
                    }
                }
                if (onCompartir != null) {
                    OutlinedButton(
                        onClick = onCompartir,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Compartir")
                    }
                }
            }

            if (onMarcarEnviado != null) {
                Button(
                    onClick = onMarcarEnviado,
                    enabled = puedeMarcarEnviado,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Text("Marcar enviado")
                }
            }
        }
    }
}
