package com.duoc.pizzeriaapp.ui.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.duoc.pizzeriaapp.modelo.Empleado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class AutenticacionViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun empleado(): Empleado = Empleado(
        nombre = "Administrador",
        usuario = "admin",
        contrasena = "admin123",
        preguntaSeguridad = "¿Cuál es el nombre de tu primera mascota?",
        respuestaSeguridad = "Firulais"
    )

    private fun crearRepositorio(): EmpleadoRepositorioFake =
        EmpleadoRepositorioFake(listOf(empleado()))

    @Test
    fun `inicia sesion con credenciales validas y cierra sesion`() {
        val viewModel = AutenticacionViewModel(crearRepositorio())

        viewModel.iniciarSesion(" Admin ", "admin123")

        assertEquals(PasoAutenticacion.AUTENTICADO, viewModel.paso.value)
        assertNotNull(viewModel.empleadoAutenticado.value)
        assertNull(viewModel.error.value)

        viewModel.cerrarSesion()

        assertEquals(PasoAutenticacion.LOGIN, viewModel.paso.value)
        assertNull(viewModel.empleadoAutenticado.value)
    }

    @Test
    fun `rechaza credenciales vacias o incorrectas`() {
        val viewModel = AutenticacionViewModel(crearRepositorio())

        viewModel.iniciarSesion("", "")
        assertEquals("Ingresa usuario y contraseña.", viewModel.error.value)
        assertEquals(PasoAutenticacion.LOGIN, viewModel.paso.value)

        viewModel.iniciarSesion("admin", "incorrecta")
        assertEquals("Usuario o contraseña incorrectos.", viewModel.error.value)
        assertEquals(PasoAutenticacion.LOGIN, viewModel.paso.value)
        assertNull(viewModel.empleadoAutenticado.value)
    }

    @Test
    fun `recuperacion muestra pregunta y exige respuesta normalizada`() {
        val viewModel = AutenticacionViewModel(crearRepositorio())

        viewModel.irARecuperacion()
        assertEquals(PasoAutenticacion.RECUPERACION_USUARIO, viewModel.paso.value)

        viewModel.buscarPreguntaSeguridad("ADMIN")
        assertEquals(PasoAutenticacion.RECUPERACION_PREGUNTA, viewModel.paso.value)
        assertEquals("¿Cuál es el nombre de tu primera mascota?", viewModel.preguntaSeguridad.value)

        viewModel.confirmarRespuestaSeguridad("firulais2")
        assertEquals("Respuesta incorrecta.", viewModel.error.value)
        assertEquals(PasoAutenticacion.RECUPERACION_PREGUNTA, viewModel.paso.value)

        viewModel.confirmarRespuestaSeguridad("  FIRULAIS ")
        assertEquals(PasoAutenticacion.RECUPERACION_NUEVA_CONTRASENA, viewModel.paso.value)
        assertNull(viewModel.error.value)
    }

    @Test
    fun `usuario inexistente informa error en recuperacion`() {
        val viewModel = AutenticacionViewModel(crearRepositorio())

        viewModel.irARecuperacion()
        viewModel.buscarPreguntaSeguridad("   ")
        assertEquals("Ingresa tu usuario.", viewModel.error.value)

        viewModel.buscarPreguntaSeguridad("nadie")
        assertEquals("Usuario no encontrado.", viewModel.error.value)
        assertEquals(PasoAutenticacion.RECUPERACION_USUARIO, viewModel.paso.value)
    }

    @Test
    fun `no permite cambiar contrasena sin confirmar la respuesta`() {
        val repositorio = crearRepositorio()
        val viewModel = AutenticacionViewModel(repositorio)

        viewModel.irARecuperacion()
        viewModel.buscarPreguntaSeguridad("admin")
        viewModel.guardarNuevaContrasena("nueva123", "nueva123")

        assertEquals(
            "Primero confirma tu respuesta de seguridad.",
            viewModel.error.value
        )
        assertNotNull(repositorio.autenticar("admin", "admin123"))
    }

    @Test
    fun `valida nueva contrasena y confirmacion antes de guardar`() {
        val repositorio = crearRepositorio()
        val viewModel = AutenticacionViewModel(repositorio)
        viewModel.irARecuperacion()
        viewModel.buscarPreguntaSeguridad("admin")
        viewModel.confirmarRespuestaSeguridad("Firulais")

        viewModel.guardarNuevaContrasena("", "")
        assertEquals("La nueva contraseña no puede estar vacía.", viewModel.error.value)

        viewModel.guardarNuevaContrasena("nueva123", "otra123")
        assertEquals("Las contraseñas no coinciden.", viewModel.error.value)
        assertEquals(PasoAutenticacion.RECUPERACION_NUEVA_CONTRASENA, viewModel.paso.value)
    }

    @Test
    fun `guarda nueva contrasena y vuelve al login sin exponer la respuesta`() {
        val repositorio = crearRepositorio()
        val viewModel = AutenticacionViewModel(repositorio)
        viewModel.irARecuperacion()
        viewModel.buscarPreguntaSeguridad("admin")
        viewModel.confirmarRespuestaSeguridad("Firulais")

        viewModel.guardarNuevaContrasena("nueva123", "nueva123")

        assertEquals(PasoAutenticacion.LOGIN, viewModel.paso.value)
        assertEquals("Contraseña actualizada. Inicia sesión.", viewModel.mensaje.value)
        assertNull(viewModel.preguntaSeguridad.value)
        assertNull(repositorio.autenticar("admin", "admin123"))
        assertNotNull(repositorio.autenticar("admin", "nueva123"))

        viewModel.iniciarSesion("admin", "nueva123")
        assertEquals(PasoAutenticacion.AUTENTICADO, viewModel.paso.value)
    }

    @Test
    fun `volver atras limpia la recuperacion`() {
        val viewModel = AutenticacionViewModel(crearRepositorio())
        viewModel.irARecuperacion()
        viewModel.buscarPreguntaSeguridad("admin")

        viewModel.volverAlPasoAnterior()
        assertEquals(PasoAutenticacion.RECUPERACION_USUARIO, viewModel.paso.value)
        assertNull(viewModel.preguntaSeguridad.value)

        viewModel.volverAlPasoAnterior()
        assertEquals(PasoAutenticacion.LOGIN, viewModel.paso.value)
    }
}
