package com.example.appmedica

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.appmedica.data.local.AppDatabase
import com.example.appmedica.data.remote.DiagnosticoDto
import com.example.appmedica.data.remote.DatosMedicosDto
import com.example.appmedica.model.Diagnostico
import com.example.appmedica.repository.*
import com.example.appmedica.ui.screens.HistorialMedicoScreen
import com.example.appmedica.ui.screens.RegistrarDiagnosticoDialog
import com.example.appmedica.viewmodel.HistorialViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

class HistorialDiagnosticosTest {
    @get:Rule val compose = createComposeRule()

    @Test fun medicoRegistraDosVisitasYRoomConservaElHistorialAlRecargar() {
        val db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext,
            AppDatabase::class.java).build()
        var viewModel: HistorialViewModel? = null
        try {
            val api = ApiMedicaPrueba()
            val ficha = pacienteRemoto()
            var diagnosticos = emptyList<DiagnosticoDto>()
            api.respuesta = datosMedicosPrueba(listOf(ficha), emptyList())
            api.alGuardarDiagnostico = { peticion ->
                diagnosticos = diagnosticos + DiagnosticoDto(peticion.p_id, peticion.p_paciente_id,
                    peticion.p_fecha, peticion.p_titulo, peticion.p_descripcion, 1, "2026-12-07T00:00:00Z")
                datosMedicosPrueba(listOf(ficha), emptyList(), diagnosticos)
            }
            api.alEditarDiagnostico = { peticion ->
                diagnosticos = diagnosticos.map {
                    if (it.id == peticion.p_id) {
                        assertEquals(it.version, peticion.p_version)
                        it.copy(fecha = peticion.p_fecha, titulo = peticion.p_titulo,
                            descripcion = peticion.p_descripcion, version = it.version + 1)
                    } else it
                }
                datosMedicosPrueba(listOf(ficha), emptyList(), diagnosticos)
            }
            val almacen = AlmacenMedico(db, { api }, { "token" })
            runBlocking { almacen.actualizar() }
            val vm = HistorialViewModel(HistorialRepository(db), DiagnosticoRepository(almacen), ficha.id, esMedico = true)
            viewModel = vm
            compose.setContent {
                MaterialTheme {
                    val historial by vm.historial.collectAsStateWithLifecycle()
                    val registro by vm.registro.collectAsStateWithLifecycle()
                    HistorialMedicoScreen(historial?.paciente, {}, vm::abrirRegistro, vm::abrirEdicion,
                        diagnosticos = historial?.diagnosticos.orEmpty())
                    if (registro.abierto) RegistrarDiagnosticoDialog(registro, vm::actualizarFormulario,
                        vm::guardarDiagnostico, vm::cerrarRegistro)
                }
            }
            compose.waitUntil(10000) { vm.historial.value != null }
            for ((fecha, titulo) in listOf("2026-01-01" to "Visita inicial", "2026-02-01" to "Seguimiento")) {
                compose.onNodeWithText("Registrar diagnóstico").performScrollTo().performClick()
                capturarSiSeSolicita("diagnostico-formulario")
                compose.onNodeWithText("Fecha de atención (AAAA-MM-DD)").performTextReplacement(fecha)
                compose.onNodeWithText("Título del diagnóstico").performTextInput(titulo)
                compose.onNodeWithText("Descripción de la atención").performTextInput("Descripción de $titulo")
                capturarSiSeSolicita("diagnostico-teclado")
                compose.onNodeWithText("Guardar diagnóstico").performClick()
                compose.waitUntil(10000) { !vm.registro.value.abierto }
                compose.onNodeWithText(titulo).assertExists()
            }
            runBlocking { almacen.actualizar() }
            compose.waitUntil(10000) { vm.historial.value?.diagnosticos?.size == 2 }
            assertEquals(listOf("Seguimiento", "Visita inicial"), vm.historial.value!!.diagnosticos.map { it.titulo })
            compose.onNodeWithText("CI: ${ficha.ci}").performScrollTo()
            capturarSiSeSolicita("historial-medico")
            compose.onNodeWithText("Seguimiento").performScrollTo()
            capturarSiSeSolicita("historial-atencion")
            compose.onNodeWithContentDescription("Editar diagnóstico: Seguimiento").performScrollTo().performClick()
            compose.onNodeWithText("Título del diagnóstico").assertTextContains("Seguimiento")
            compose.onNodeWithText("Título del diagnóstico").performTextReplacement("Seguimiento corregido")
            compose.onNodeWithText("Descripción de la atención").performTextReplacement("Evaluación corregida")
            compose.onNodeWithText("Guardar cambios").performClick()
            compose.waitUntil(10000) { !vm.registro.value.abierto }
            runBlocking { almacen.actualizar() }
            compose.waitUntil(10000) { vm.historial.value?.diagnosticos?.firstOrNull()?.version == 2 }
            assertEquals(2, vm.historial.value!!.diagnosticos.size)
            assertEquals("Seguimiento corregido", vm.historial.value!!.diagnosticos.first().titulo)
            assertEquals("Evaluación corregida", vm.historial.value!!.diagnosticos.first().descripcion)
            assertEquals("Visita inicial", vm.historial.value!!.diagnosticos.last().titulo)
        } finally {
            runBlocking { viewModel?.viewModelScope?.coroutineContext?.get(Job)?.cancelAndJoin() }
            db.close()
        }
    }
    @Test fun pacienteConsultaHistorialSinAccionesDeEscritura() {
        val db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext,
            AppDatabase::class.java).build()
        var viewModel: HistorialViewModel? = null
        try {
            val api = ApiMedicaPrueba()
            val vm = HistorialViewModel(HistorialRepository(db), DiagnosticoRepository(AlmacenMedico(db, { api }, { "token" })), "p")
            val diagnostico = Diagnostico(fecha = "2026-01-01", titulo = "Control", descripcion = "Consulta")
            val ficha = com.example.appmedica.model.Paciente("p", "Ana", "López", "", "12345678",
                "ana@example.com", "70000000", java.time.LocalDate.of(2000, 1, 1))
            viewModel = vm
            compose.setContent { MaterialTheme { HistorialMedicoScreen(ficha, {}, diagnosticos = listOf(diagnostico)) } }
            compose.onNodeWithText("Control").assertExists()
            compose.onNodeWithText("Editar diagnóstico").assertDoesNotExist()
            compose.onNodeWithText("Registrar diagnóstico").assertDoesNotExist()
            capturarSiSeSolicita("historial-paciente")
            compose.runOnIdle {
                vm.abrirRegistro()
                vm.abrirEdicion(diagnostico)
                vm.guardarDiagnostico()
                assertFalse(vm.registro.value.abierto)
                assertNull(api.ultimaPeticion)
            }
        } finally {
            runBlocking { viewModel?.viewModelScope?.coroutineContext?.get(Job)?.cancelAndJoin() }
            db.close()
        }
    }

    private fun capturarSiSeSolicita(nombre: String) {
        if (InstrumentationRegistry.getArguments().getString("captura") != "diagnostico" ||
            android.os.Build.VERSION.SDK_INT < 29) return
        compose.waitForIdle()
        val instrumentacion = InstrumentationRegistry.getInstrumentation()
        val resolver = instrumentacion.targetContext.contentResolver
        val uri = checkNotNull(resolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            android.content.ContentValues().apply {
                put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "$nombre.png")
                put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/AppMedicaPruebas/diagnostico")
                put(android.provider.MediaStore.Images.Media.IS_PENDING, 1)
            }))
        resolver.openOutputStream(uri)!!.use {
            checkNotNull(instrumentacion.uiAutomation.takeScreenshot())
                .compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
        resolver.update(uri, android.content.ContentValues().apply {
            put(android.provider.MediaStore.Images.Media.IS_PENDING, 0)
        }, null, null)
    }
}
