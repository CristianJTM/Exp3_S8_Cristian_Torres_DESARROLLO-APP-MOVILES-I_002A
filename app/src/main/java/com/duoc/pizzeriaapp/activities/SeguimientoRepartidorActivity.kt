package com.duoc.pizzeriaapp.activities

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.duoc.pizzeriaapp.intents.IntentsPedido
import com.duoc.pizzeriaapp.ui.pantallas.PantallaSeguimientoRepartidor
import com.duoc.pizzeriaapp.ui.theme.PizzeriaAppTheme

// Segunda Activity real: muestra el repartidor del pedido recibido por
// Intent explícito desde MainActivity o por el deep link de confirmación.
class SeguimientoRepartidorActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Si falta el extra, la pantalla muestra "Pedido no encontrado".
        val idPedido = intent.getIntExtra(IntentsPedido.EXTRA_PEDIDO_ID, ID_INVALIDO)

        setContent {
            PizzeriaAppTheme {
                PantallaSeguimientoRepartidor(
                    pedidoId = idPedido,
                    onVolver = { finish() },
                    onCompartir = { pedido -> startActivity(IntentsPedido.compartir(this, pedido)) }
                )
            }
        }
    }

    companion object {
        private const val ID_INVALIDO = -1
    }
}
