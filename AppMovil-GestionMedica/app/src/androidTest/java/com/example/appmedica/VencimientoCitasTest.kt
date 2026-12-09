package com.example.appmedica

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.appmedica.data.local.AppDatabase
import com.example.appmedica.data.remote.*
import com.example.appmedica.model.*
import com.example.appmedica.repository.*
import java.io.IOException
import java.time.LocalDateTime
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.Assert.*
import org.junit.Test

class VencimientoCitasTest {
    @Test fun relojYRespuestaRemotaActualizanAmbasAgendasSinInventarEstados() = runBlocking {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        val medicoDb = Room.inMemoryDatabaseBuilder(contexto, AppDatabase::class.java).build()
        val pacienteDb = Room.inMemoryDatabaseBuilder(contexto, AppDatabase::class.java).build()
        try {
            val api = ApiMedicaPrueba()
            val cita = CitaDto("c", "pac-1", "2030-01-02", "10:00", "Control", EstadoCita.PENDIENTE)
            api.respuesta = datosMedicosPrueba(listOf(pacienteRemoto()), listOf(cita))
            val medico = AlmacenMedico(medicoDb, { api }, { "medico-demo" })
            val paciente = AlmacenMedico(pacienteDb, { api }, { "paciente-demo" })
            medico.actualizar()
            paciente.actualizar()
            val tiempo = MutableStateFlow(LocalDateTime.parse("2030-01-02T09:59"))
            val repoMedico = CitaRepository(medico, tiempo)
            val repoPaciente = CitaRepository(paciente, tiempo)
            val emisiones = mutableListOf<List<Cita>>()
            val job = launch { repoMedico.observarAgenda(null, null).collect { emisiones.add(it) } }
            withTimeout(5000) { while (emisiones.none { it.size == 1 }) delay(10) }
            tiempo.value = LocalDateTime.parse("2030-01-02T10:00")
            withTimeout(5000) { while (emisiones.last().isNotEmpty()) delay(10) }
            assertNull(repoPaciente.observarProxima("pac-1").first())
            assertEquals(EstadoCita.PENDIENTE, repoPaciente.observarCita("c").first()?.estado)
            api.fallo = IOException("offline")
            try { paciente.actualizar(); fail("Debe fallar sin conexión") } catch (_: ErrorOperacion) {}
            assertEquals(EstadoCita.PENDIENTE, repoPaciente.observarCita("c").first()?.estado)
            api.fallo = null
            api.respuesta = api.respuesta.copy(citas = listOf(cita.copy(estado = EstadoCita.RECHAZADA)))
            try { repoPaciente.responder("c", EstadoCita.ACEPTADA, RolUsuario.PACIENTE); fail("Debe avisar vencimiento") }
            catch (_: ErrorOperacion) {}
            medico.actualizar()
            assertEquals(EstadoCita.RECHAZADA, repoPaciente.observarCita("c").first()?.estado)
            assertEquals(listOf("c"), repoMedico.observarAgenda(EstadoCita.RECHAZADA, null).first().map { it.id })
            assertEquals(listOf("c"), repoPaciente.observarAgenda(EstadoCita.RECHAZADA, "pac-1").first().map { it.id })
            assertTrue(repoPaciente.observarAgenda(null, "otro").first().isEmpty())
            job.cancelAndJoin()
        } finally { medicoDb.close(); pacienteDb.close() }
    }
}
