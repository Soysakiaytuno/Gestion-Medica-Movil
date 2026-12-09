package com.example.appmedica

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import com.example.appmedica.ui.components.EnlacesSoporte
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.appmedica.model.Paciente
import com.example.appmedica.model.PerfilUsuario
import com.example.appmedica.model.RolUsuario
import com.example.appmedica.ui.screens.PerfilScreen
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PerfilScreenTest {
    @get:Rule val compose = createComposeRule()
    private val medico = PerfilUsuario("demo", "Dra. Andrea Ríos", "andrea@example.org", RolUsuario.MEDICO, true)

    @Test
    fun medicoMuestraLosDatosDelPerfilYLasAccionesDeSesion() {
        var vueltas = 0
        var cierres = 0
        compose.setContent {
            MaterialTheme { PerfilScreen(medico, null, { cierres++ }, { vueltas++ }) }
        }
        compose.onNodeWithText(medico.nombre).assertIsDisplayed()
        compose.onAllNodesWithText(medico.correo).assertCountEquals(2)
        compose.onAllNodesWithText("Sin información").assertCountEquals(4)
        compose.onNodeWithText("Resumen").assertDoesNotExist()
        compose.onNodeWithText("Editar datos").assertDoesNotExist()
        compose.onNodeWithContentDescription("Volver").performClick()
        compose.onNodeWithText("Cerrar sesión").performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle {
            assertEquals(1, vueltas)
            assertEquals(1, cierres)
        }
    }

    @Test
    fun medicoPuedeLeerLosCamposYSalirEnPantallaPequenaConLetraGrande() {
        compose.setContent {
            val densidad = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(densidad, fontScale = 1.8f)) {
                Box(Modifier.size(240.dp, 320.dp)) {
                    MaterialTheme { PerfilScreen(medico, null, {}, {}) }
                }
            }
        }
        listOf(medico.nombre, "Correo electrónico", "Teléfono", "Especialidad", "Matrícula",
            "Consultorio", "Cerrar sesión").forEach {
            compose.onNodeWithText(it).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun pacienteConservaSuFichaYNoRecibeDatosProfesionales() {
        val ficha = Paciente(nombre = "Ana", apellidoPaterno = "Ríos", apellidoMaterno = "",
            ci = "1234567", email = "ana@example.org", celular = "70000000",
            fechaNacimiento = LocalDate.of(1995, 6, 10))
        val perfil = medico.copy(rol = RolUsuario.PACIENTE, nombre = ficha.nombre,
            correo = ficha.email, pacienteId = ficha.id)
        compose.setContent { MaterialTheme { PerfilScreen(perfil, ficha, {}, {}) } }
        for (texto in listOf("Paciente", ficha.ci, ficha.celular, ficha.fechaNacimiento.toString(), "Edad")) {
            compose.onNodeWithText(texto).assertIsDisplayed()
        }
        compose.onNodeWithText("Especialidad").assertDoesNotExist()
        compose.onNodeWithText("Cerrar sesión").assertHasClickAction()
    }
    @Test fun medicoAbrePrivacidadYEliminacionEnElNavegador() = comprobarEnlaces(RolUsuario.MEDICO)
    @Test fun pacienteAbrePrivacidadYEliminacionEnElNavegador() = comprobarEnlaces(RolUsuario.PACIENTE)

    private fun comprobarEnlaces(rol: RolUsuario) {
        val abiertos = mutableListOf<String>()
        val navegador = object : UriHandler { override fun openUri(uri: String) { abiertos += uri } }
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides navegador) {
                MaterialTheme { PerfilScreen(medico.copy(rol = rol), null, {}, {}) }
            }
        }
        compose.onNodeWithText("Soporte y privacidad").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Política de privacidad").performScrollTo().performClick()
        compose.onNodeWithText("Solicitar eliminación de cuenta").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(listOf(EnlacesSoporte.PRIVACIDAD, EnlacesSoporte.ELIMINAR_CUENTA), abiertos)
        }
    }
}
