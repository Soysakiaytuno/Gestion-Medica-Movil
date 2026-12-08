package com.example.appmedica

import android.content.ContentValues
import android.graphics.Bitmap
import android.provider.MediaStore
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.example.appmedica.model.FormularioCita
import com.example.appmedica.model.Paciente
import com.example.appmedica.model.RolUsuario
import com.example.appmedica.ui.screens.FormularioCitaScreen
import com.example.appmedica.ui.screens.RegistrarPacienteScreen
import com.example.appmedica.ui.theme.AzulOscuro
import com.example.appmedica.ui.theme.AzulPrincipal
import com.example.appmedica.viewmodel.AgendaDatos
import com.example.appmedica.viewmodel.CitasEstado
import com.example.appmedica.viewmodel.RegistroPacienteFormulario
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 29)
class FormulariosColorVisualTest {
    @get:Rule val compose = createComposeRule()

    private val material3DefaultPurple = Color(0xFF6750A4)

    private val pacientePrueba = Paciente(
        id = "pac-form-visual",
        nombre = "Lucía",
        apellidoPaterno = "Fernández",
        apellidoMaterno = "Vargas",
        ci = "8451230",
        email = "lucia.fernandez@ejemplo.com",
        celular = "71234567",
        fechaNacimiento = LocalDate.of(1994, 6, 18)
    )

    @Test
    fun registrarPacienteUsaColorUnicoAzulPrincipalYCapturaPantalla() {
        compose.setContent {
            RegistrarPacienteScreen(
                formulario = RegistroPacienteFormulario(
                    nombre = "Lucía",
                    apellidoPaterno = "Fernández",
                    apellidoMaterno = "Vargas",
                    ci = "8451230",
                    fechaNacimiento = "1994-06-18",
                    email = "lucia.fernandez@ejemplo.com",
                    celular = "71234567"
                ),
                mensajeError = "",
                guardando = false,
                onFormularioChange = {},
                onGuardar = {},
                onVolver = {}
            )
        }

        compose.onNodeWithText("Registrar Paciente").assertIsDisplayed()
        compose.onNodeWithText("Nombre:").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Primer apellido:").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Segundo apellido (opcional):").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("CI (7 u 8 dígitos):").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Fecha Nacimiento (AAAA-MM-DD):").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Email:").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Celular (mínimo 8 dígitos):").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Nombre:").performScrollTo()
        compose.onNodeWithText("Guardar Paciente").assertIsDisplayed()
        compose.onNodeWithText("Cancelar").assertIsDisplayed()

        val captura = capturarYVerificarColores(
            tituloBarra = "Registrar Paciente",
            textoBotonPrimario = "Guardar Paciente"
        )
        guardarPngEnMediaStore(captura, "formulario-agregar-paciente.png")
    }

    @Test
    fun formularioCitaUsaColorUnicoAzulPrincipalYCapturaPantalla() {
        compose.setContent {
            FormularioCitaScreen(
                datos = AgendaDatos(pacientes = listOf(pacientePrueba), cargando = false),
                estado = CitasEstado(
                    rol = RolUsuario.MEDICO,
                    formulario = FormularioCita(
                        pacienteId = pacientePrueba.id,
                        fecha = "2026-12-20",
                        hora = "10:30",
                        motivo = "Control médico general"
                    )
                ),
                busqueda = "Lucía Fernández",
                coincidencias = listOf(pacientePrueba),
                onBusquedaChange = {},
                onCambio = {},
                onGuardar = {},
                onVolver = {}
            )
        }

        compose.onNodeWithText("Nueva Cita").assertIsDisplayed()
        compose.onNodeWithText("Paciente").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Fecha (AAAA-MM-DD)").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Hora (HH:mm)").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Motivo de la cita").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Guardar Cita").assertIsDisplayed()
        compose.onNodeWithText("Cancelar").assertIsDisplayed()

        val captura = capturarYVerificarColores(
            tituloBarra = "Nueva Cita",
            textoBotonPrimario = "Guardar Cita"
        )
        guardarPngEnMediaStore(captura, "formulario-crear-cita.png")
    }

    private fun capturarYVerificarColores(
        tituloBarra: String,
        textoBotonPrimario: String
    ): ImageBitmap {
        compose.waitForIdle()
        val tituloBounds = compose.onNodeWithText(tituloBarra).fetchSemanticsNode().boundsInRoot
        val botonBounds = compose.onNode(hasText(textoBotonPrimario) and hasClickAction())
            .fetchSemanticsNode().boundsInRoot

        val image = compose.onRoot().captureToImage()
        val pixels = image.toPixelMap()

        val topBarRect = Rect(
            left = 0f,
            top = 0f,
            right = pixels.width.toFloat(),
            bottom = (tituloBounds.bottom + 24f).coerceAtMost(pixels.height.toFloat())
        )
        assertTrue(
            "La barra superior de '$tituloBarra' debe usar AzulPrincipal",
            contieneColorEnRegion(pixels, topBarRect, AzulPrincipal)
        )
        assertTrue(
            "El botón '$textoBotonPrimario' debe usar AzulPrincipal",
            contieneColorEnRegion(pixels, botonBounds, AzulPrincipal)
        )

        val pantallaCompleta = Rect(0f, 0f, pixels.width.toFloat(), pixels.height.toFloat())
        assertFalse(
            "No debe quedar AzulOscuro en '$tituloBarra'",
            contieneColorEnRegion(pixels, pantallaCompleta, AzulOscuro)
        )
        assertFalse(
            "No debe quedar púrpura predeterminado de Material 3 en '$tituloBarra'",
            contieneColorEnRegion(pixels, pantallaCompleta, material3DefaultPurple)
        )

        return image
    }

    private fun contieneColorEnRegion(
        pixels: PixelMap,
        region: Rect,
        objetivo: Color,
        tolerancia: Int = 4
    ): Boolean {
        val minX = region.left.roundToInt().coerceIn(0, pixels.width - 1)
        val maxX = (region.right.roundToInt() - 1).coerceIn(minX, pixels.width - 1)
        val minY = region.top.roundToInt().coerceIn(0, pixels.height - 1)
        val maxY = (region.bottom.roundToInt() - 1).coerceIn(minY, pixels.height - 1)
        val targetArgb = objetivo.toArgb()
        val targetR = android.graphics.Color.red(targetArgb)
        val targetG = android.graphics.Color.green(targetArgb)
        val targetB = android.graphics.Color.blue(targetArgb)

        for (y in minY..maxY) {
            for (x in minX..maxX) {
                val argb = pixels[x, y].toArgb()
                if (abs(android.graphics.Color.red(argb) - targetR) <= tolerancia &&
                    abs(android.graphics.Color.green(argb) - targetG) <= tolerancia &&
                    abs(android.graphics.Color.blue(argb) - targetB) <= tolerancia
                ) {
                    return true
                }
            }
        }
        return false
    }

    private fun guardarPngEnMediaStore(image: ImageBitmap, nombreArchivo: String) {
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
            image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
    }
}
