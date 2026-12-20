package com.duoc.pizzeriaapp

import com.duoc.pizzeriaapp.activities.MainActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Pruebas instrumentadas de navegación y formularios sobre MainActivity.
@RunWith(AndroidJUnit4::class)
class NavegacionInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    // La app abre en el login; se ingresa con el empleado demo antes de navegar.
    private fun iniciarSesionDemo() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("campoUsuario").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("campoUsuario").performTextInput("admin")
        composeRule.onNodeWithTag("campoContrasena").performTextInput("admin123")
        composeRule.onNodeWithTag("botonIngresar").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithContentDescription("Abrir menú").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("campoContacto").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun elMenuNavegaAClientes() {
        iniciarSesionDemo()
        composeRule.onNodeWithContentDescription("Abrir menú").performClick()

        // Las 4 opciones del menú (Resumen coincide con el titulo, se omiten duplicados).
        composeRule.onNodeWithText("Clientes").assertIsDisplayed()
        composeRule.onNodeWithText("Productos").assertIsDisplayed()
        composeRule.onNodeWithText("Pedidos").assertIsDisplayed()

        composeRule.onNodeWithText("Clientes").performClick()

        // La carga simulada dura 400 ms; se espera a que aparezca el contenido.
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Ana Pérez").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Ana Pérez").assertIsDisplayed()
    }

    @Test
    fun elFormularioMuestraErrorPorCampoYConservaDatos() {
        iniciarSesionDemo()
        // Espera a que termine la carga inicial y aparezca el formulario.
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("campoContacto").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("campoContacto").performTextInput("123")
        composeRule.onNodeWithTag("campoCorreo").performTextInput("correo@demo.com")
        composeRule.onNodeWithTag("botonRegistrarCliente")
            .performScrollTo()
            .performClick()

        // Errores independientes: nombre vacio y telefono invalido.
        composeRule.onNodeWithText("El nombre es obligatorio.").assertExists()
        composeRule.onNodeWithText("Teléfono no válido (ej: +56 9 5555 1111).").assertExists()

        // El correo ya ingresado no se borra al fallar la validacion.
        composeRule.onNodeWithTag("campoCorreo").assertTextContains("correo@demo.com")
    }
}
