package com.duoc.pizzeriaapp.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.duoc.pizzeriaapp.modelo.Empleado
import com.duoc.pizzeriaapp.repositorio.EmpleadoRepositorio

enum class PasoAutenticacion {
    LOGIN,
    RECUPERACION_USUARIO,
    RECUPERACION_PREGUNTA,
    RECUPERACION_NUEVA_CONTRASENA,
    AUTENTICADO
}

// Estado de login y recuperacion por pregunta de seguridad.
// El ViewModel valida la respuesta antes de pedir el cambio de contrasena.
class AutenticacionViewModel(
    private val empleadoRepositorio: EmpleadoRepositorio
) : ViewModel() {

    private val _paso = MutableLiveData(PasoAutenticacion.LOGIN)
    val paso: LiveData<PasoAutenticacion> = _paso

    private val _preguntaSeguridad = MutableLiveData<String?>(null)
    val preguntaSeguridad: LiveData<String?> = _preguntaSeguridad

    private val _error = MutableLiveData<String?>(null)
    val error: LiveData<String?> = _error

    private val _mensaje = MutableLiveData<String?>(null)
    val mensaje: LiveData<String?> = _mensaje

    private val _empleadoAutenticado = MutableLiveData<Empleado?>(null)
    val empleadoAutenticado: LiveData<Empleado?> = _empleadoAutenticado

    private var empleadoRecuperacion: Empleado? = null
    private var respuestaConfirmada: Boolean = false

    fun iniciarSesion(usuario: String, contrasena: String) {
        _mensaje.value = null
        if (usuario.isBlank() || contrasena.isBlank()) {
            _error.value = "Ingresa usuario y contraseña."
            return
        }

        val empleado: Empleado? = empleadoRepositorio.autenticar(usuario, contrasena)
        if (empleado == null) {
            _error.value = "Usuario o contraseña incorrectos."
            return
        }

        limpiarRecuperacion()
        _error.value = null
        _empleadoAutenticado.value = empleado
        _paso.value = PasoAutenticacion.AUTENTICADO
    }

    fun irARecuperacion() {
        limpiarRecuperacion()
        _error.value = null
        _mensaje.value = null
        _paso.value = PasoAutenticacion.RECUPERACION_USUARIO
    }

    fun buscarPreguntaSeguridad(usuario: String) {
        _error.value = null
        if (usuario.isBlank()) {
            _error.value = "Ingresa tu usuario."
            return
        }

        val empleado: Empleado? = empleadoRepositorio.obtenerPorUsuario(usuario)
        if (empleado == null) {
            _error.value = "Usuario no encontrado."
            return
        }

        empleadoRecuperacion = empleado
        respuestaConfirmada = false
        _preguntaSeguridad.value = empleado.preguntaSeguridad
        _paso.value = PasoAutenticacion.RECUPERACION_PREGUNTA
    }

    fun confirmarRespuestaSeguridad(respuesta: String) {
        val empleado: Empleado = empleadoRecuperacion ?: run {
            volverAlLogin()
            return
        }

        _error.value = null
        if (respuesta.isBlank() || !empleado.verificarRespuesta(respuesta)) {
            _error.value = "Respuesta incorrecta."
            return
        }

        respuestaConfirmada = true
        _paso.value = PasoAutenticacion.RECUPERACION_NUEVA_CONTRASENA
    }

    fun guardarNuevaContrasena(nueva: String, confirmacion: String) {
        val empleado: Empleado = empleadoRecuperacion ?: run {
            volverAlLogin()
            return
        }
        if (!respuestaConfirmada) {
            _error.value = "Primero confirma tu respuesta de seguridad."
            return
        }

        _error.value = null
        if (nueva.isBlank()) {
            _error.value = "La nueva contraseña no puede estar vacía."
            return
        }
        if (nueva != confirmacion) {
            _error.value = "Las contraseñas no coinciden."
            return
        }

        if (!empleadoRepositorio.restablecerContrasena(empleado.usuario, nueva)) {
            _error.value = "No se pudo actualizar la contraseña."
            return
        }

        limpiarRecuperacion()
        _empleadoAutenticado.value = null
        _paso.value = PasoAutenticacion.LOGIN
        _mensaje.value = "Contraseña actualizada. Inicia sesión."
    }

    fun volverAlPasoAnterior() {
        when (_paso.value) {
            PasoAutenticacion.RECUPERACION_PREGUNTA -> {
                empleadoRecuperacion = null
                respuestaConfirmada = false
                _preguntaSeguridad.value = null
                _error.value = null
                _paso.value = PasoAutenticacion.RECUPERACION_USUARIO
            }
            PasoAutenticacion.RECUPERACION_NUEVA_CONTRASENA -> {
                respuestaConfirmada = false
                _error.value = null
                _paso.value = PasoAutenticacion.RECUPERACION_PREGUNTA
            }
            PasoAutenticacion.RECUPERACION_USUARIO -> volverAlLogin()
            else -> Unit
        }
    }

    fun volverAlLogin() {
        limpiarRecuperacion()
        _error.value = null
        _mensaje.value = null
        _paso.value = PasoAutenticacion.LOGIN
    }

    fun cerrarSesion() {
        limpiarRecuperacion()
        _empleadoAutenticado.value = null
        _error.value = null
        _mensaje.value = null
        _paso.value = PasoAutenticacion.LOGIN
    }

    private fun limpiarRecuperacion() {
        empleadoRecuperacion = null
        respuestaConfirmada = false
        _preguntaSeguridad.value = null
    }
}
