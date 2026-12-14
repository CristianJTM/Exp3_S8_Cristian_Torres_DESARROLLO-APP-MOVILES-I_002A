package com.duoc.pizzeriaapp

import android.Manifest
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.duoc.pizzeriaapp.modelo.EstadoPedido
import com.duoc.pizzeriaapp.modelo.Pedido
import com.duoc.pizzeriaapp.repositorio.RepositorioProvider
import com.duoc.pizzeriaapp.ui.ResumenScreen
import com.duoc.pizzeriaapp.ui.theme.PizzeriaAppTheme
import kotlinx.coroutines.launch

// Host de la app: además de montar :ui, cumple el rol de capa Android de la
// semana 8 (Intents, Service, receiver dinámico y deep link).
class MainActivity : ComponentActivity() {

    // Estado anterior por pedido: la primera emisión solo siembra la base y
    // no notifica, para no avisar al abrir la app.
    private val estadosPrevios = mutableMapOf<Int, EstadoPedido>()
    private var pedidoPendienteNotificar: Pedido? = null
    private var receptorConectividad: ConectividadReceiver? = null

    // El permiso se pide en el momento de la transición, no al crear la app.
    private val permisoNotificaciones = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        val pendiente = pedidoPendienteNotificar
        pedidoPendienteNotificar = null
        if (concedido && pendiente != null) {
            iniciarNotificacion(pendiente)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                ResumenScreen(
                    onVerSeguimiento = { idPedido ->
                        startActivity(IntentsPedido.seguimiento(this, idPedido))
                    },
                    onCompartir = { pedido ->
                        startActivity(IntentsPedido.compartir(this, pedido))
                    }
                )
            }
        }

        observarCambiosDeEstado()

        // Evita reprocesar el deep link al recrear la Activity por rotación.
        if (savedInstanceState == null) {
            atenderEnlace(intent)
        }
    }

    override fun onStart() {
        super.onStart()
        registrarReceptorConectividad()
    }

    override fun onStop() {
        super.onStop()
        desregistrarReceptorConectividad()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        atenderEnlace(intent)
    }

    // Observa el repositorio (no el ViewModel) y notifica solo transiciones
    // hacia EN_CAMINO o ENVIADO mientras la app está visible.
    private fun observarCambiosDeEstado() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                RepositorioProvider.pedidos.pedidos.collect { pedidos ->
                    for (pedido in pedidos) {
                        val estadoAnterior = estadosPrevios[pedido.id]
                        estadosPrevios[pedido.id] = pedido.estado
                        val cambioRelevante = estadoAnterior != null &&
                            estadoAnterior != pedido.estado &&
                            (pedido.estado == EstadoPedido.EN_CAMINO ||
                                pedido.estado == EstadoPedido.ENVIADO)
                        if (cambioRelevante) {
                            solicitarYNotificar(pedido)
                        }
                    }
                }
            }
        }
    }

    private fun solicitarYNotificar(pedido: Pedido) {
        val permisoConcedido = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

        if (permisoConcedido) {
            iniciarNotificacion(pedido)
            return
        }
        pedidoPendienteNotificar = pedido
        permisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun iniciarNotificacion(pedido: Pedido) {
        startService(
            NotificacionPedidoService.intentPara(
                contexto = this,
                idPedido = pedido.id,
                estado = pedido.estado.descripcion,
                cliente = pedido.cliente.nombre
            )
        )
    }

    // Lectura del deep link pizzeriaapp://confirmacion/{idPedido}.
    private fun atenderEnlace(intent: Intent?) {
        val idPedido = IntentsPedido.idDeConfirmacion(intent?.data) ?: return
        val pedido = RepositorioProvider.pedidos.obtenerPorId(idPedido)
        if (pedido == null) {
            Toast.makeText(this, "Pedido #$idPedido no encontrado.", Toast.LENGTH_SHORT).show()
            return
        }
        Toast.makeText(this, "Confirmación del pedido #$idPedido.", Toast.LENGTH_SHORT).show()
        startActivity(IntentsPedido.seguimiento(this, idPedido))
    }

    // Registro dinámico: CONNECTIVITY_ACTION no funciona desde el Manifest.
    @Suppress("DEPRECATION")
    private fun registrarReceptorConectividad() {
        if (receptorConectividad != null) {
            return
        }
        val receptor = ConectividadReceiver()
        ContextCompat.registerReceiver(
            this,
            receptor,
            IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        receptorConectividad = receptor
    }

    private fun desregistrarReceptorConectividad() {
        val receptor = receptorConectividad ?: return
        unregisterReceiver(receptor)
        receptorConectividad = null
    }
}
