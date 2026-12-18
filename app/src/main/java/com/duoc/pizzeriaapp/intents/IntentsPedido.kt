package com.duoc.pizzeriaapp.intents

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.duoc.pizzeriaapp.activities.SeguimientoRepartidorActivity
import com.duoc.pizzeriaapp.modelo.Pedido
import java.net.URI
import java.net.URISyntaxException

// Construcción centralizada de los Intents de pedidos (paso 3 de la pauta).
// :ui solo avisa qué pedido abrir/compartir; los Intent viven en :app.
object IntentsPedido {

    private const val ESQUEMA = "pizzeriaapp"
    private const val HOST_CONFIRMACION = "confirmacion"

    // Clave compartida del id de pedido entre Activity, Service e Intents.
    const val EXTRA_PEDIDO_ID = "extra_pedido_id"

    // Intent explícito hacia la Activity de seguimiento (única fuente).
    fun seguimiento(contexto: Context, idPedido: Int): Intent =
        Intent(contexto, SeguimientoRepartidorActivity::class.java)
            .putExtra(EXTRA_PEDIDO_ID, idPedido)

    // Intent implícito de compartir con hoja de elección del sistema.
    fun compartir(contexto: Context, pedido: Pedido): Intent {
        val repartidor = pedido.repartidor?.nombre ?: "Sin asignar"
        val texto = buildString {
            appendLine("Pedido #${pedido.id}")
            appendLine("Cliente: ${pedido.cliente.nombre}")
            appendLine("Estado: ${pedido.estado.descripcion}")
            appendLine("Repartidor: $repartidor")
            append("Total: \$${pedido.calcularTotal().toInt()}")
        }
        val enviar = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Pedido #${pedido.id}")
            putExtra(Intent.EXTRA_TEXT, texto)
        }
        return Intent.createChooser(enviar, "Compartir pedido")
    }

    // Deep link propio para abrir la confirmación de un pedido desde fuera.
    fun confirmacion(idPedido: Int): Uri =
        Uri.parse("$ESQUEMA://$HOST_CONFIRMACION/$idPedido")

    // Devuelve el id solo si el enlace tiene el esquema y host esperados.
    fun idDeConfirmacion(uri: Uri?): Int? = idDeConfirmacionDesdeTexto(uri?.toString())

    // Lógica pura reutilizable desde tests JVM sin depender de android.net.Uri.
    internal fun idDeConfirmacionDesdeTexto(uriTexto: String?): Int? {
        if (uriTexto == null) {
            return null
        }
        val uri = try {
            URI(uriTexto)
        } catch (e: URISyntaxException) {
            return null
        }
        if (uri.scheme != ESQUEMA || uri.host != HOST_CONFIRMACION) {
            return null
        }
        val ultimoSegmento = uri.path.orEmpty()
            .split('/')
            .lastOrNull { it.isNotEmpty() }
            ?: return null
        return ultimoSegmento.toIntOrNull()
    }
}
