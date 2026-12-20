package com.duoc.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duoc.pizzeriaapp.modelo.Pedido
import com.duoc.pizzeriaapp.repositorio.RepositorioProvider
import com.duoc.pizzeriaapp.ui.viewmodel.FiltroPedidos
import com.duoc.pizzeriaapp.ui.viewmodel.OrdenPedidos
import com.duoc.pizzeriaapp.ui.viewmodel.PedidosViewModel
import com.duoc.pizzeriaapp.utils.formatearMonto
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// Pedidos activos, enviados (historial) y cancelados, con filtro y orden.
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
    val cancelados by pedidosViewModel.pedidosCancelados.observeAsState(emptyList())
    val filtro by pedidosViewModel.filtroPedidos.observeAsState(FiltroPedidos.TODOS)
    val orden by pedidosViewModel.ordenPedidos.observeAsState(OrdenPedidos.FECHA_DESC)
    val desde by pedidosViewModel.desde.observeAsState()
    val hasta by pedidosViewModel.hasta.observeAsState()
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Estado:", style = MaterialTheme.typography.bodyMedium)
            FiltroPedidos.entries.forEach { opcion ->
                Button(
                    onClick = { pedidosViewModel.cambiarFiltro(opcion) },
                    enabled = opcion != filtro,
                    modifier = Modifier.testTag("botonFiltro${opcion.name}")
                ) {
                    Text(opcion.etiqueta)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Fechas:", style = MaterialTheme.typography.bodyMedium)
            SelectorFecha(
                etiqueta = "Desde",
                fecha = desde,
                testTag = "botonFechaDesde",
                onFechaSeleccionada = { pedidosViewModel.cambiarDesde(it) }
            )
            SelectorFecha(
                etiqueta = "Hasta",
                fecha = hasta,
                testTag = "botonFechaHasta",
                onFechaSeleccionada = { pedidosViewModel.cambiarHasta(it) }
            )
            if (desde != null || hasta != null) {
                OutlinedButton(
                    onClick = { pedidosViewModel.limpiarFiltroFechas() },
                    modifier = Modifier.testTag("botonLimpiarFechas")
                ) {
                    Text("Limpiar fechas")
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Ordenar:", style = MaterialTheme.typography.bodyMedium)
            OrdenPedidos.entries.forEach { opcion ->
                Button(
                    onClick = { pedidosViewModel.cambiarOrden(opcion) },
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

        val hayFiltroFecha: Boolean = desde != null || hasta != null
        if (activos.isEmpty() && enviados.isEmpty() && cancelados.isEmpty()) {
            Text(
                text = if (filtro == FiltroPedidos.TODOS && !hayFiltroFecha) {
                    "No hay pedidos registrados."
                } else {
                    "No hay pedidos para el filtro seleccionado."
                },
                style = MaterialTheme.typography.bodyLarge
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (activos.isNotEmpty()) {
                    item { Text("Activos", style = MaterialTheme.typography.titleMedium) }
                    items(activos, key = { it.id }) { pedido ->
                        TarjetaPedido(
                            pedido = pedido,
                            onMarcarEnviado = { pedidosViewModel.marcarEnviado(pedido) },
                            puedeMarcarEnviado = pedidosViewModel.puedeMarcarEnviado(pedido),
                            onCancelar = { pedidosViewModel.cancelarPedido(pedido) },
                            puedeCancelar = pedidosViewModel.puedeCancelar(pedido),
                            onVerSeguimiento = { onVerSeguimiento(pedido.id) },
                            onCompartir = { onCompartir(pedido) }
                        )
                    }
                }

                if (enviados.isNotEmpty()) {
                    item { Text("Enviados", style = MaterialTheme.typography.titleMedium) }
                    items(enviados, key = { it.id }) { pedido ->
                        TarjetaPedido(
                            pedido = pedido,
                            onMarcarEnviado = null,
                            puedeMarcarEnviado = false,
                            onCancelar = null,
                            puedeCancelar = false,
                            onVerSeguimiento = { onVerSeguimiento(pedido.id) },
                            onCompartir = { onCompartir(pedido) }
                        )
                    }
                }

                if (cancelados.isNotEmpty()) {
                    item { Text("Cancelados", style = MaterialTheme.typography.titleMedium) }
                    items(cancelados, key = { it.id }) { pedido ->
                        TarjetaPedido(
                            pedido = pedido,
                            onMarcarEnviado = null,
                            puedeMarcarEnviado = false,
                            onCancelar = null,
                            puedeCancelar = false,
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
    onCancelar: (() -> Unit)?,
    puedeCancelar: Boolean,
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

            if (onCancelar != null) {
                OutlinedButton(
                    onClick = onCancelar,
                    enabled = puedeCancelar,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .testTag("botonCancelarPedido-${pedido.id}")
                ) {
                    Text("Cancelar pedido")
                }
            }
        }
    }
}

// Selector de fecha Material3; null representa un extremo sin limite.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorFecha(
    etiqueta: String,
    fecha: LocalDate?,
    testTag: String,
    onFechaSeleccionada: (LocalDate?) -> Unit
) {
    var mostrarDialogo by remember { mutableStateOf(false) }

    OutlinedButton(
        onClick = { mostrarDialogo = true },
        modifier = Modifier.testTag(testTag)
    ) {
        Text("$etiqueta: ${fecha?.toString() ?: "Cualquiera"}")
    }

    if (mostrarDialogo) {
        val estadoPicker = rememberDatePickerState(
            initialSelectedDateMillis = fecha
                ?.atStartOfDay(ZoneOffset.UTC)
                ?.toInstant()
                ?.toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { mostrarDialogo = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val seleccionada: LocalDate? = estadoPicker.selectedDateMillis?.let { millis ->
                            Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        onFechaSeleccionada(seleccionada)
                        mostrarDialogo = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogo = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = estadoPicker)
        }
    }
}
