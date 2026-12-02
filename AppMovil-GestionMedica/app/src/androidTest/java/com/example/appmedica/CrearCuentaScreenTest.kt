package com.example.appmedica

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.appmedica.ui.screens.CrearCuentaScreen
import com.example.appmedica.viewmodel.CrearCuentaEstado
import com.example.appmedica.viewmodel.CrearCuentaFormulario
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CrearCuentaScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun formularioIncompletoNoPermiteCrearLaCuenta() {
        var envios = 0
        compose.setContent {
            MaterialTheme {
                CrearCuentaScreen(
                    estado = CrearCuentaEstado(
                        formulario = CrearCuentaFormulario(correo = "paciente@example.com", contrasena = "Clave1234")
                    ),
                    onFormularioChange = {},
                    onCrearCuenta = { envios++ },
                    onVolver = {}
                )
            }
        }

        compose.onNodeWithText("Crear cuenta").performScrollTo().assertIsNotEnabled()
        compose.runOnIdle { assertEquals(0, envios) }
    }

    @Test
    fun escribirActualizaElFormularioYEnviaUnaVez() {
        val estado = mutableStateOf(CrearCuentaEstado())
        var envios = 0
        compose.setContent {
            MaterialTheme {
                CrearCuentaScreen(
                    estado = estado.value,
                    onFormularioChange = { cambio ->
                        estado.value = estado.value.copy(formulario = cambio(estado.value.formulario))
                    },
                    onCrearCuenta = { envios++ },
                    onVolver = {}
                )
            }
        }

        compose.onNodeWithContentDescription("Correo electrónico")
            .performScrollTo().performTextInput("paciente@example.com")
        compose.onNodeWithContentDescription("Contraseña")
            .performScrollTo().performTextInput("Clave1234")
        compose.onNodeWithContentDescription("Confirmar contraseña")
            .performScrollTo().performTextInput("Clave1234")
        compose.onNodeWithText("Crear cuenta")
            .performScrollTo().assertIsEnabled().performClick()
        compose.runOnIdle {
            assertEquals(1, envios)
            assertEquals(
                CrearCuentaFormulario("paciente@example.com", "Clave1234", "Clave1234"),
                estado.value.formulario
            )
        }
    }

    @Test
    fun registrandoBloqueaLosCamposYElBoton() {
        compose.setContent {
            MaterialTheme {
                CrearCuentaScreen(
                    estado = CrearCuentaEstado(registrando = true),
                    onFormularioChange = {},
                    onCrearCuenta = {},
                    onVolver = {}
                )
            }
        }

        compose.onNodeWithText("Creando cuenta…").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithContentDescription("Correo electrónico").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Contraseña").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Confirmar contraseña").assertIsNotEnabled()
    }

    @Test
    fun muestraElErrorRecibido() {
        compose.setContent {
            MaterialTheme {
                CrearCuentaScreen(
                    estado = CrearCuentaEstado(mensajeError = "Las contraseñas no coinciden."),
                    onFormularioChange = {},
                    onCrearCuenta = {},
                    onVolver = {}
                )
            }
        }

        compose.onNodeWithText("Las contraseñas no coinciden.")
            .performScrollTo().assertIsDisplayed()
    }

    @Test
    fun correoEnviadoMuestraLaConfirmacionYVuelveAlLogin() {
        var vueltas = 0
        compose.setContent {
            MaterialTheme {
                CrearCuentaScreen(
                    estado = CrearCuentaEstado(correoEnviado = "paciente@example.com"),
                    onFormularioChange = {},
                    onCrearCuenta = {},
                    onVolver = { vueltas++ }
                )
            }
        }

        compose.onNodeWithText("Revisa tu correo").assertIsDisplayed()
        compose.onNodeWithText("paciente@example.com").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Ir a iniciar sesión").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, vueltas) }
    }
}
