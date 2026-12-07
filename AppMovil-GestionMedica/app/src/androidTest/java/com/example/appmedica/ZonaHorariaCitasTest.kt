package com.example.appmedica

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.appmedica.data.local.AppDatabase
import com.example.appmedica.data.remote.*
import com.example.appmedica.model.*
import com.example.appmedica.repository.*
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.TimeZone
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ZonaHorariaCitasTest {
    @Test fun registroUsaLaHoraConfirmadaEnAmbasZonasDelDispositivo() = runBlocking {
        val anterior = TimeZone.getDefault()
        val db = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext, AppDatabase::class.java
        ).build()
        try {
            val api = ApiMedicaPrueba().apply {
                respuesta = DatosMedicosDto(listOf(pacienteRemoto()), emptyList())
            }
            val almacen = AlmacenMedico(db, { api }, { "sesion-demo" })
            val repository = CitaRepository(almacen)
            for (zona in listOf("GMT", "America/La_Paz")) {
                TimeZone.setDefault(TimeZone.getTimeZone(zona))
                almacen.reloj.confirmar("2026-12-07T22:47:00Z")
                val formulario = FormularioCita(pacienteId = "pac-1", fecha = "2026-12-07",
                    hora = "18:50", motivo = "Control")
                repository.guardar(formulario, RolUsuario.MEDICO)
                assertEquals("18:50", (api.ultimaPeticion as GuardarCitaPeticion).p_hora)
                for (hora in listOf("18:46", "18:47")) {
                    api.ultimaPeticion = null
                    try {
                        repository.guardar(formulario.copy(hora = hora), RolUsuario.MEDICO)
                        fail("Debe rechazar pasado o límite en $zona")
                    } catch (error: IllegalArgumentException) {
                        assertEquals("La cita debe ser en una fecha y hora futuras.", error.message)
                    }
                    assertNull(api.ultimaPeticion)
                }
                // Cubre el valor predeterminado sin depender de la zona del teléfono.
                val futura = LocalDateTime.now(ZoneId.of("America/La_Paz")).plusMinutes(2)
                assertNull(validarCita(formulario.copy(fecha = futura.toLocalDate().toString(),
                    hora = futura.format(DateTimeFormatter.ofPattern("HH:mm")))))
            }
        } finally {
            TimeZone.setDefault(anterior)
            db.close()
        }
    }
}
