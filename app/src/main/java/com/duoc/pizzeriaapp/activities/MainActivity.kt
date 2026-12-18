package com.duoc.pizzeriaapp.activities

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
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
import com.duoc.pizzeriaapp.PizzeriaApp
import com.duoc.pizzeriaapp.connectivity.ConectividadMonitor
import com.duoc.pizzeriaapp.intents.IntentsPedido
import com.duoc.pizzeriaapp.notifications.NotificacionPedidoCoordinador
import com.duoc.pizzeriaapp.repositorio.RepositorioProvider
import com.duoc.pizzeriaapp.ui.ResumenScreen
import com.duoc.pizzeriaapp.ui.theme.PizzeriaAppTheme
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

// Host de la app: monta :ui, atiende el deep link, solicita el permiso de
// notificaciones pendiente y registra el monitor de conectividad.
class MainActivity : ComponentActivity() {

    private val coordinador: NotificacionPedidoCoordinador
        get() = (application as PizzeriaApp).notificaciones

    private var monitorConectividad: ConectividadMonitor? = null
    private var permisoEnCurso = false

    // El permiso se pide cuando el coordinador deja un aviso pendiente.
    private val permisoNotificaciones = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        permisoEnCurso = false
        val pendiente = coordinador.permisoPendiente.value
        if (pendiente != null) {
            coordinador.resolverPermiso(pendiente, concedido)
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

        observarPermisosPendientes()

        // Evita reprocesar el deep link al recrear la Activity por rotación.
        if (savedInstanceState == null) {
            atenderEnlace(intent)
        }
    }

    override fun onStart() {
        super.onStart()
        iniciarMonitorConectividad()
    }

    override fun onStop() {
        super.onStop()
        monitorConectividad?.detener()
        monitorConectividad = null
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        atenderEnlace(intent)
    }

    // Si hay un aviso esperando permiso, se solicita POST_NOTIFICATIONS en
    // Android 13+ y se continúa al recibir el resultado.
    private fun observarPermisosPendientes() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                coordinador.permisoPendiente.collect { pendiente ->
                    if (pendiente == null) {
                        return@collect
                    }
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                        coordinador.resolverPermiso(pendiente, true)
                        return@collect
                    }
                    val concedido = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (concedido) {
                        coordinador.resolverPermiso(pendiente, true)
                    } else if (!permisoEnCurso) {
                        permisoEnCurso = true
                        permisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }
        }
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

    private fun iniciarMonitorConectividad() {
        if (monitorConectividad != null) {
            return
        }
        val monitor = ConectividadMonitor(this) {
            Toast.makeText(
                this,
                "Wi-Fi conectado: pedidos sincronizados (simulado).",
                Toast.LENGTH_SHORT
            ).show()
        }
        monitor.iniciar()
        monitorConectividad = monitor
    }
}
