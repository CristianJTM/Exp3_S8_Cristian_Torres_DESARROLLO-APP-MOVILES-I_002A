package com.duoc.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.duoc.pizzeriaapp.ui.R
import com.duoc.pizzeriaapp.ui.componentes.Greeting
import com.duoc.pizzeriaapp.ui.navegacion.Pantalla
import com.duoc.pizzeriaapp.ui.viewmodel.MainViewModel
import com.duoc.pizzeriaapp.ui.viewmodel.RegistroViewModel

// Contenido de Resumen: saludo, totales, accesos y formularios.
@Composable
internal fun PantallaResumen(
    mainViewModel: MainViewModel,
    registroViewModel: RegistroViewModel,
    onNavegar: (Pantalla) -> Unit = {}
) {
    val totalClientes by mainViewModel.totalClientes.observeAsState(0)
    val totalPedidos by mainViewModel.totalPedidos.observeAsState(0)
    val nombreUltimoCliente by mainViewModel.nombreUltimoCliente.observeAsState("Sin clientes")
    val mensaje by registroViewModel.mensaje.observeAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Logotipo propio (recurso vectorial de :ui) sobre el saludo exacto.
        Image(
            painter = painterResource(id = R.drawable.logo_pizzeria),
            contentDescription = "Logotipo de PizzeriaApp",
            modifier = Modifier.size(96.dp)
        )

        Greeting(name = "Android")

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Resumen", style = MaterialTheme.typography.titleLarge)
                Text("Clientes registrados: $totalClientes", style = MaterialTheme.typography.bodyLarge)
                Text("Pedidos realizados: $totalPedidos", style = MaterialTheme.typography.bodyLarge)
                Text("Último cliente: $nombreUltimoCliente", style = MaterialTheme.typography.bodyLarge)
            }
        }

        // Accesos directos visibles, adicionales al menú de la TopAppBar.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onNavegar(Pantalla.Clientes) },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
            ) {
                Text("Ver Clientes", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
                onClick = { onNavegar(Pantalla.Productos) },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
            ) {
                Text("Ver Productos", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
                onClick = { onNavegar(Pantalla.Pedidos) },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
            ) {
                Text("Ver Pedidos", style = MaterialTheme.typography.labelMedium)
            }
        }

        mensaje?.let { texto ->
            Text(
                text = texto,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        FormularioCliente(registroViewModel)
        FormularioPedido(registroViewModel)
    }
}
