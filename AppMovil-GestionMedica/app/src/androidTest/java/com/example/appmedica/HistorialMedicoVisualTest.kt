package com.example.appmedica

import android.content.ContentValues
import android.graphics.Bitmap
import android.provider.MediaStore
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.example.appmedica.model.Diagnostico
import com.example.appmedica.model.Paciente
import com.example.appmedica.model.calcularEdad
import com.example.appmedica.ui.screens.HistorialMedicoScreen
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 29)
class HistorialMedicoVisualTest {
    @get:Rule val compose = createComposeRule()

    private val paciente = Paciente(
        id = "pac-historial-visual",
        nombre = "Lucía",
        apellidoPaterno = "Fernández",
        apellidoMaterno = "Vargas",
        ci = "8451230",
        email = "lucia.fernandez@ejemplo.com",
        celular = "71234567",
        fechaNacimiento = LocalDate.of(1994, 6, 18)
    )

    private val diagnosticoEditadoMultilinea = Diagnostico(
        id = "diag-editado",
        fecha = "2026-11-28",
        titulo = "Control de hipertensión arterial",
        descripcion = "Paciente acude a control periódico con presión arterial estabilizada en 120/78 mmHg.\n" +
            "Se mantiene esquema actual de losartán 50 mg cada 24 horas.\n" +
            "Se refuerza dieta hiposódica, hidratación adecuada y actividad física moderada de 30 minutos diarios.\n" +
            "Solicitar perfil lipídico, glucemia en ayunas y control renal en cuatro semanas.",
        version = 2
    )

    private val diagnosticoInicial = Diagnostico(
        id = "diag-inicial",
        fecha = "2026-10-12",
        titulo = "Evaluación clínica inicial",
        descripcion = "Consulta general por cefalea ocasional. Examen físico sin hallazgos agudos.",
        version = 1
    )

    private val diagnosticos = listOf(diagnosticoEditadoMultilinea, diagnosticoInicial)

    @Test
    fun vistaMedicoMuestraFichaCompletaDiagnosticoEditadoYCapturaPantalla() {
        var agregarPresionado = false
        var diagnosticoEditado: Diagnostico? = null

        compose.setContent {
            MaterialTheme {
                HistorialMedicoScreen(
                    paciente = paciente,
                    onVolver = {},
                    onAgregarDiagnostico = { agregarPresionado = true },
                    onEditarDiagnostico = { diagnosticoEditado = it },
                    diagnosticos = diagnosticos
                )
            }
        }

        verificarEncabezadoYFichaPaciente(totalDiagnosticos = diagnosticos.size)
        compose.onNodeWithText("Registrar diagnóstico").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Lucía Fernández Vargas").performScrollTo()
        capturarPantalla("historial-medico-doctor.png")

        compose.onNodeWithText("Registrar diagnóstico").performClick()
        assertTrue(agregarPresionado)

        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Historial de atenciones"))
        compose.onNodeWithText("Historial de atenciones").assertIsDisplayed()
        compose.onNodeWithText(diagnosticos.size.toString()).assertIsDisplayed()

        compose.onNode(hasScrollAction()).performScrollToNode(hasText(diagnosticoEditadoMultilinea.titulo))
        compose.onNodeWithText("Fecha: ${formatoFecha(diagnosticoEditadoMultilinea.fecha)}").assertIsDisplayed()
        compose.onNodeWithText("Editado").assertIsDisplayed()
        compose.onNodeWithText(diagnosticoEditadoMultilinea.titulo).assertIsDisplayed()
        compose.onNodeWithText("DETALLE DE LA CONSULTA").assertIsDisplayed()

        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Ver más"))
        compose.onNodeWithText("Ver más").performScrollTo().assertIsDisplayed()
        capturarPantalla("historial-medico-diagnostico.png")

        compose.onNodeWithText("Ver más").performScrollTo().performClick()
        compose.onNodeWithText("Ver menos").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Ver más").assertDoesNotExist()
        compose.onNodeWithText("Ver menos").performScrollTo().performClick()
        compose.onNodeWithText("Ver más").performScrollTo().assertIsDisplayed()

        val descripcionEditar = "Editar diagnóstico: ${diagnosticoEditadoMultilinea.titulo}"
        compose.onNode(hasScrollAction()).performScrollToNode(hasContentDescription(descripcionEditar))
        compose.onNodeWithContentDescription(descripcionEditar).performScrollTo().assertIsDisplayed().performClick()
        assertEquals(diagnosticoEditadoMultilinea.id, diagnosticoEditado?.id)
    }

    @Test
    fun vistaPacienteSoloLecturaOcultaAccionesDeMedicoYConservaDatos() {
        compose.setContent {
            MaterialTheme {
                HistorialMedicoScreen(
                    paciente = paciente,
                    onVolver = {},
                    onAgregarDiagnostico = null,
                    onEditarDiagnostico = null,
                    diagnosticos = diagnosticos
                )
            }
        }

        verificarEncabezadoYFichaPaciente(totalDiagnosticos = diagnosticos.size)
        compose.onNodeWithText("Registrar diagnóstico").assertDoesNotExist()
        compose.onNodeWithText("Editar diagnóstico").assertDoesNotExist()
        compose.onNodeWithContentDescription("Editar diagnóstico: ${diagnosticoEditadoMultilinea.titulo}")
            .assertDoesNotExist()

        compose.onNode(hasScrollAction()).performScrollToNode(hasText(diagnosticoEditadoMultilinea.titulo))
        compose.onNodeWithText("Historial de atenciones").assertIsDisplayed()
        compose.onNodeWithText("Editado").assertIsDisplayed()
        compose.onNodeWithText(diagnosticoEditadoMultilinea.titulo).assertIsDisplayed()
        compose.onNodeWithText("DETALLE DE LA CONSULTA").assertIsDisplayed()
        capturarPantalla("historial-medico-paciente.png")
    }

    @Test
    fun historialVacioMuestraEstadoVacioYPermiteVolver() {
        var volverPresionado = false

        compose.setContent {
            MaterialTheme {
                HistorialMedicoScreen(
                    paciente = paciente,
                    onVolver = { volverPresionado = true },
                    onAgregarDiagnostico = {},
                    onEditarDiagnostico = {},
                    diagnosticos = emptyList()
                )
            }
        }

        verificarEncabezadoYFichaPaciente(totalDiagnosticos = 0)
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Un historial por comenzar"))
        compose.onNodeWithText("Historial de atenciones").assertIsDisplayed()
        compose.onAllNodesWithText("0").assertCountEquals(2)
        compose.onNodeWithText("Un historial por comenzar").assertIsDisplayed()
        compose.onNodeWithText("Este paciente aún no tiene diagnósticos registrados.").assertIsDisplayed()

        compose.onNodeWithContentDescription("Volver").performClick()
        assertTrue(volverPresionado)
    }

    @Test
    fun pacienteNuloMuestraMensajeDeRespaldo() {
        compose.setContent {
            MaterialTheme {
                HistorialMedicoScreen(
                    paciente = null,
                    onVolver = {}
                )
            }
        }

        compose.onNodeWithText("Historial médico").assertIsDisplayed()
        compose.onNodeWithText("Registro de atenciones").assertIsDisplayed()
        compose.onNodeWithText("No se encontró información del paciente.").assertIsDisplayed()
        compose.onNodeWithText("Registrar diagnóstico").assertDoesNotExist()
        compose.onNodeWithText("Historial de atenciones").assertDoesNotExist()
    }

    private fun verificarEncabezadoYFichaPaciente(totalDiagnosticos: Int) {
        compose.onNodeWithText("Historial médico").assertIsDisplayed()
        compose.onNodeWithText("Registro de atenciones").assertIsDisplayed()
        compose.onNodeWithContentDescription("Volver").assertIsDisplayed()

        compose.onNodeWithText("Lucía Fernández Vargas").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("CI: ${paciente.ci}").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Nacimiento").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(formatoFecha(paciente.fechaNacimiento.toString())).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Edad").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("${calcularEdad(paciente.fechaNacimiento)} años").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Email: ${paciente.email}").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Celular: ${paciente.celular}").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Diagnósticos registrados: $totalDiagnosticos").performScrollTo().assertIsDisplayed()
    }

    private fun formatoFecha(fecha: String): String = LocalDate.parse(fecha)
        .format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.forLanguageTag("es")))

    private fun capturarPantalla(nombreArchivo: String) {
        compose.waitForIdle()
        val etapa = InstrumentationRegistry.getArguments().getString("captura", "despues")
        val resolver = InstrumentationRegistry.getInstrumentation().targetContext.contentResolver
        val uri = checkNotNull(
            resolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, nombreArchivo)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/AppMedicaPruebas/$etapa")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            )
        )
        resolver.openOutputStream(uri)!!.use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
    }
}
