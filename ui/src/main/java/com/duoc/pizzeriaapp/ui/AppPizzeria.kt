package com.duoc.pizzeriaapp.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duoc.pizzeriaapp.modelo.Pedido
import com.duoc.pizzeriaapp.repositorio.RepositorioProvider
import com.duoc.pizzeriaapp.ui.pantallas.PantallaAutenticacion
import com.duoc.pizzeriaapp.ui.viewmodel.AutenticacionViewModel
import com.duoc.pizzeriaapp.ui.viewmodel.PasoAutenticacion

// Raiz Compose: gate de autenticacion antes del host de navegacion existente.
// El deep link de confirmacion sigue atendido por MainActivity sin pasar por aqui.
@Composable
fun AppPizzeria(
    autenticacionViewModel: AutenticacionViewModel = viewModel {
        AutenticacionViewModel(RepositorioProvider.empleados)
    },
    onVerSeguimiento: (Int) -> Unit = {},
    onCompartir: (Pedido) -> Unit = {}
) {
    val paso by autenticacionViewModel.paso.observeAsState(PasoAutenticacion.LOGIN)
    val autenticado = paso == PasoAutenticacion.AUTENTICADO

    Crossfade(
        targetState = autenticado,
        animationSpec = tween(300),
        label = "transicionAuthApp"
    ) { estaAutenticado ->
        if (estaAutenticado) {
            ResumenScreen(
                onVerSeguimiento = onVerSeguimiento,
                onCompartir = onCompartir,
                onCerrarSesion = autenticacionViewModel::cerrarSesion
            )
        } else {
            PantallaAutenticacion(autenticacionViewModel)
        }
    }
}
