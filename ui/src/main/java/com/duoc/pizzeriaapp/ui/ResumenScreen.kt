package com.duoc.pizzeriaapp.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duoc.pizzeriaapp.modelo.Pedido
import com.duoc.pizzeriaapp.repositorio.RepositorioProvider
import com.duoc.pizzeriaapp.ui.navegacion.MenuNavegacion
import com.duoc.pizzeriaapp.ui.navegacion.NavegacionViewModel
import com.duoc.pizzeriaapp.ui.navegacion.Pantalla
import com.duoc.pizzeriaapp.ui.pantallas.PantallaClientes
import com.duoc.pizzeriaapp.ui.pantallas.PantallaPedidos
import com.duoc.pizzeriaapp.ui.pantallas.PantallaProductos
import com.duoc.pizzeriaapp.ui.pantallas.PantallaResumen
import com.duoc.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.duoc.pizzeriaapp.ui.viewmodel.MainViewModel
import com.duoc.pizzeriaapp.ui.viewmodel.PedidosViewModel
import com.duoc.pizzeriaapp.ui.viewmodel.RegistroViewModel

// Host de la app: barra superior con menú y navegación con fade entre pantallas.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResumenScreen(
    navegacionViewModel: NavegacionViewModel = viewModel(),
    mainViewModel: MainViewModel = viewModel {
        MainViewModel(
            clienteRepositorio = RepositorioProvider.clientes,
            pedidoRepositorio = RepositorioProvider.pedidos
        )
    },
    registroViewModel: RegistroViewModel = viewModel {
        RegistroViewModel(
            clienteRepositorio = RepositorioProvider.clientes,
            productoRepositorio = RepositorioProvider.productos,
            pedidoRepositorio = RepositorioProvider.pedidos
        )
    },
    pedidosViewModel: PedidosViewModel = viewModel {
        PedidosViewModel(RepositorioProvider.pedidos)
    },
    onVerSeguimiento: (Int) -> Unit = {},
    onCompartir: (Pedido) -> Unit = {},
    onCerrarSesion: (() -> Unit)? = null
) {
    val pantallaActual by navegacionViewModel.pantallaActual.observeAsState(Pantalla.Resumen)
    val isLoading by navegacionViewModel.isLoading.observeAsState(true)
    val pantallaEnCarga by navegacionViewModel.pantallaEnCarga.observeAsState(Pantalla.Resumen)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(if (isLoading) pantallaEnCarga.titulo else pantallaActual.titulo)
                },
                actions = {
                    if (onCerrarSesion != null) {
                        TextButton(onClick = onCerrarSesion) {
                            Text("Salir")
                        }
                    }
                    MenuNavegacion(onSeleccionar = navegacionViewModel::navegar)
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Contenido de la pantalla activa; se desvanece al iniciar la carga.
            AnimatedVisibility(
                visible = !isLoading,
                enter = fadeIn(tween(300)),
                exit = fadeOut(tween(300)),
                modifier = Modifier.fillMaxSize()
            ) {
                when (pantallaActual) {
                    Pantalla.Resumen -> PantallaResumen(
                        mainViewModel = mainViewModel,
                        registroViewModel = registroViewModel,
                        onNavegar = navegacionViewModel::navegar
                    )
                    Pantalla.Clientes -> PantallaClientes()
                    Pantalla.Productos -> PantallaProductos()
                    Pantalla.Pedidos -> PantallaPedidos(
                        pedidosViewModel = pedidosViewModel,
                        onVerSeguimiento = onVerSeguimiento,
                        onCompartir = onCompartir
                    )
                }
            }

            // Progreso durante la transición: nunca convive con el contenido final.
            AnimatedVisibility(
                visible = isLoading,
                enter = fadeIn(tween(300)),
                exit = fadeOut(tween(300)),
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = pantallaEnCarga.mensajeCarga,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ResumenScreenPreview() {
    PizzeriaAppTheme {
        ResumenScreen()
    }
}
