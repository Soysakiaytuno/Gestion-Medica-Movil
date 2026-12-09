package com.example.appmedica

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.appmedica.data.local.AppDatabase
import com.example.appmedica.data.remote.CitaDto
import com.example.appmedica.data.remote.DatosMedicosDto
import com.example.appmedica.data.remote.GuardarCitaPeticion
import com.example.appmedica.model.EstadoCita
import com.example.appmedica.model.PerfilUsuario
import com.example.appmedica.model.RolUsuario
import com.example.appmedica.navigation.AppNavigation
import com.example.appmedica.repository.AlmacenMedico
import com.example.appmedica.repository.CitaRepository
import com.example.appmedica.repository.PacienteRepository
import com.example.appmedica.repository.HistorialRepository
import com.example.appmedica.repository.DiagnosticoRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class InicioMedicoTest {
    @get:Rule val compose = createComposeRule()
    private val db = Room.inMemoryDatabaseBuilder(
        InstrumentationRegistry.getInstrumentation().targetContext, AppDatabase::class.java
    ).build()
    private val api = ApiMedicaPrueba()
    private val almacen = AlmacenMedico(db, { api }, { "sesion-de-prueba" })
    private val paciente = pacienteRemoto().copy(nombre = "Ana", apellidoPaterno = "Ríos")
    private val fecha = LocalDate.now().plusDays(2).toString()

    @After fun cerrar() { db.close() }

    private fun inicio(sinPacientes: Boolean = false, compacto: Boolean = false, nombre: String = "Dra. Ruiz") {
        api.respuesta = datosMedicosPrueba(if (sinPacientes) emptyList() else listOf(paciente), emptyList())
        runBlocking { almacen.actualizar() }
        val pacientes = PacienteRepository(almacen)
        val citas = CitaRepository(almacen)
        val historial = HistorialRepository(db)
        val diagnosticos = DiagnosticoRepository(almacen)
        val recetas = com.example.appmedica.repository.RecetaRepository(almacen)
        val perfil = PerfilUsuario("medico", nombre, "demo@example.org", RolUsuario.MEDICO, true)
        compose.setContent {
            MaterialTheme {
                if (compacto) {
                    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.8f)) {
                        Box(Modifier.size(280.dp, 420.dp)) { AppNavigation(pacientes, citas, perfil, historial, diagnosticos, recetas) }
                    }
                } else {
                    AppNavigation(pacientes, citas, perfil, historial, diagnosticos, recetas)
                }
            }
        }
    }

    private fun enInicio(texto: String) {
        compose.onNodeWithTag("lista_inicio").performScrollToNode(hasText(texto))
        compose.onNodeWithText(texto).assertIsDisplayed()
    }

    private fun volver() = compose.onNodeWithContentDescription("Volver").performClick()

    @Test fun encabezadoSimplificadoYAgendaConservanSeparacionesDeDoceDp() {
        inicio()
        compose.onNodeWithText("Dr. Ruiz").assertIsDisplayed()
        compose.onNodeWithText("Gestión Médica").assertDoesNotExist()
        val encabezado = compose.onNodeWithTag("encabezado_medico").fetchSemanticsNode().boundsInRoot
        val fila = compose.onNodeWithTag("fila_proxima_cita").fetchSemanticsNode().boundsInRoot
        val tarjeta = compose.onNodeWithTag("tarjeta_proxima_cita").fetchSemanticsNode().boundsInRoot
        val espacio = with(compose.density) { 12.dp.toPx() }
        assertEquals(espacio, fila.top - encabezado.bottom, 1f)
        assertEquals(espacio, tarjeta.top - fila.bottom, 1f)
        val agenda = compose.onNodeWithText("Ver agenda").fetchSemanticsNode().boundsInRoot
        org.junit.Assert.assertTrue(agenda.height >= with(compose.density) { 48.dp.toPx() })
    }

    @Test fun crearDesdeInicioGuardaYAbreElDetalleDeLaProximaCita() {
        inicio()
        compose.onNodeWithText("Agendar cita").performClick()
        compose.onNodeWithText("Nueva Cita").assertIsDisplayed()
        compose.onNodeWithText("Paciente").performTextReplacement("Ana")
        compose.onNodeWithText("Ana Ríos (CI: ${paciente.ci})").performClick()
        compose.onNodeWithText("Fecha (AAAA-MM-DD)").performTextReplacement(fecha)
        compose.onNodeWithText("Hora (HH:mm)").performTextReplacement("13:20")
        compose.onNodeWithText("Motivo de la cita").performTextReplacement("Control")
        val cita = CitaDto("turno", paciente.id, fecha, "13:20", "Control", EstadoCita.PENDIENTE)
        api.respuesta = datosMedicosPrueba(listOf(paciente), listOf(cita))
        compose.onNodeWithText("Guardar Cita").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Ver detalles").fetchSemanticsNodes().isNotEmpty() }
        val peticion = api.ultimaPeticion as GuardarCitaPeticion
        assertEquals(paciente.id, peticion.p_paciente_id)
        assertEquals(fecha, peticion.p_fecha)
        assertEquals("13:20", peticion.p_hora)
        assertEquals("Control", peticion.p_motivo)
        compose.onNodeWithText("Ver detalles").performClick()
        compose.onNodeWithText("Detalle de Cita").assertIsDisplayed()
        volver()
        enInicio("Agendar cita")
    }

    @Test fun agendaSinProximaCitaYFormularioRegresanAlOrigen() {
        inicio()
        enInicio("No hay próximas citas.")
        compose.onNodeWithText("Ver agenda").performClick()
        compose.onNodeWithText("Tu Agenda de Consultas").assertIsDisplayed()
        compose.onNodeWithText("Crear cita").performClick()
        compose.onNodeWithText("Cancelar").performClick()
        compose.onNodeWithText("Tu Agenda de Consultas").assertIsDisplayed()
        volver()
        compose.onNodeWithText("Agendar cita").performClick()
        compose.onNodeWithText("Motivo de la cita").performTextReplacement("Borrador")
        compose.onNodeWithText("Cancelar").performClick()
        compose.onNodeWithText("Agendar cita").performClick()
        compose.onNodeWithText("Borrador").assertDoesNotExist()
        volver()
        enInicio("Agendar cita")
    }

    @Test fun filtraPorNombreYAbreHistorialConLetraGrande() {
        inicio(compacto = true, nombre = "Dr. Alejandro Fernando Rodríguez Villarroel")
        enInicio("Dr. Alejandro Fernando Rodríguez Villarroel")
        enInicio("Ana Ríos")
        compose.onNodeWithText("AR", useUnmergedTree = true).assertExists()
        enInicio("Buscar nombre")
        compose.onNode(hasSetTextAction()).performTextReplacement("nadie")
        enInicio("No se encontraron coincidencias.")
        compose.onNode(hasSetTextAction()).performTextReplacement("rÍo")
        enInicio("Más detalles")
        compose.onNodeWithText("Más detalles").performClick()
        compose.onNodeWithText("CI: ${paciente.ci}").assertExists()
        volver()
        enInicio("Ana Ríos")
    }

    @Test fun inicioVacioConservaAccesosAlPerfilRecetaYRegistro() {
        inicio(sinPacientes = true)
        enInicio("Aún no hay pacientes registrados.")
        enInicio("Agendar cita")
        compose.onNodeWithContentDescription("Perfil del médico").performClick()
        compose.onNodeWithText("Mi perfil").assertIsDisplayed()
        volver()
        compose.onNodeWithText("Recetar").performClick()
        compose.onNodeWithText("Paso 1 de 3 · Paciente").assertIsDisplayed()
        compose.onNodeWithText("Siguiente").assertIsNotEnabled()
        volver()
        compose.onNodeWithText("Agregar\npaciente").performClick()
        compose.onNodeWithText("Guardar Paciente").assertExists()
        volver()
        enInicio("Agendar cita")
    }
}
