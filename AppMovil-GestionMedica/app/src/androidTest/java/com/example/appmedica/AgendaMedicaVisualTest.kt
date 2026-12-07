package com.example.appmedica

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.*
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.appmedica.model.*
import com.example.appmedica.ui.screens.AgendaCitasScreen
import com.example.appmedica.viewmodel.*
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AgendaMedicaVisualTest {
    @get:Rule val compose = createComposeRule()
    private val paciente = Paciente("p", "Ana", "Ríos", "", "1234567", "demo@example.org",
        "70000000", LocalDate.of(2000, 1, 1))
    private val citas = EstadoCita.entries.mapIndexed { i, estado ->
        Cita("c$i", "p", "2030-01-02", "1$i:00", "Consulta de seguimiento", estado)
    }

    @Test fun filtrosYAccionesConservanSusCallbacks() {
        val filtros = mutableListOf<EstadoCita?>()
        val detalles = mutableListOf<String>()
        var nuevas = 0
        var vueltas = 0
        compose.setContent {
            var filtro by remember { mutableStateOf<EstadoCita?>(null) }
            val estado = CitasEstado(RolUsuario.MEDICO, filtro = filtro)
            MaterialTheme {
                AgendaCitasScreen(AgendaDatos(listOf(paciente), citas, false, consulta = estado.consulta),
                    estado, { filtro = it; filtros.add(it) }, { nuevas++ }, { detalles.add(it) }, { vueltas++ })
            }
        }
        compose.onNodeWithText("Crear cita").performClick()
        for ((texto, _) in listOf("Pendientes" to EstadoCita.PENDIENTE, "Aceptadas" to EstadoCita.ACEPTADA,
            "Rechazadas" to EstadoCita.RECHAZADA, "Todas" to null)) {
            compose.onNodeWithText(texto).performScrollTo().performClick().assertIsSelected()
        }
        compose.onAllNodesWithText("Ver cita")[0].performScrollTo().performClick()
        compose.onNodeWithContentDescription("Volver").performClick()
        compose.runOnIdle {
            assertEquals(listOf(EstadoCita.PENDIENTE, EstadoCita.ACEPTADA, EstadoCita.RECHAZADA, null), filtros)
            assertEquals(listOf("c0"), detalles)
            assertEquals(1, nuevas)
            assertEquals(1, vueltas)
        }
    }

    @Test fun textoAmpliadoPermiteLeerMotivoLargoYAbrirCita() {
        val motivo = "Consulta de seguimiento y evaluación de resultados de laboratorio"
        var abierto = false
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.8f)) {
                Box(Modifier.size(280.dp, 480.dp)) {
                    val estado = CitasEstado(RolUsuario.MEDICO)
                    MaterialTheme { AgendaCitasScreen(
                        AgendaDatos(listOf(paciente.copy(nombre = "Ana María Fernanda")),
                            listOf(citas.first().copy(motivo = motivo)), false, consulta = estado.consulta),
                        estado, {}, {}, { abierto = true }, {}) }
                }
            }
        }
        compose.onNodeWithText(motivo).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Ver cita").performScrollTo().performClick()
        compose.runOnIdle { org.junit.Assert.assertTrue(abierto) }
    }

    @Test fun estadosYCapturaDeLaAgenda() {
        compose.setContent {
            val estado = CitasEstado(RolUsuario.MEDICO)
            MaterialTheme { AgendaCitasScreen(AgendaDatos(listOf(paciente), citas, false, consulta = estado.consulta),
                estado, {}, {}, {}, {}) }
        }
        for (estado in EstadoCita.entries) {
            compose.onNodeWithText(estado.etiqueta).performScrollTo().assertIsDisplayed()
        }
        compose.onNodeWithText("Crear cita").performScrollTo()
        if (InstrumentationRegistry.getArguments().getString("captura_agenda") == "1") {
            val file = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "agenda-medica.png")
            file.outputStream().use {
                compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
    }
}
