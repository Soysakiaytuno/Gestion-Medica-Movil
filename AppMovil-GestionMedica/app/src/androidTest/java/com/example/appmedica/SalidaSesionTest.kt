package com.example.appmedica

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.WorkManager
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.ExistingPeriodicWorkPolicy
import java.util.concurrent.TimeUnit
import com.example.appmedica.data.local.AppDatabase
import com.example.appmedica.model.Cita
import com.example.appmedica.model.EstadoCita
import com.example.appmedica.model.RolUsuario
import com.example.appmedica.repository.comprobarCuentaActual
import com.example.appmedica.utils.*
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.time.LocalDate

class SalidaSesionTest {
    private val contexto get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun salirBorraTodasLasTablasYLosRecordatoriosDeLaCuenta() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(contexto, AppDatabase::class.java).build()
        try {
            val sql = db.openHelper.writableDatabase
            sql.execSQL("INSERT INTO pacientes VALUES('p','Ana','López','','12345678','ana@example.com','70000000','2000-01-01')")
            sql.execSQL("INSERT INTO diagnosticos VALUES('d','p','2026-01-01','Control','Consulta',1,'2026-01-01T00:00:00Z')")
            sql.execSQL("INSERT INTO citas(id,pacienteId,fecha,hora,motivo,estado,notificado) VALUES('c','p','2030-01-01','10:00','Control','ACEPTADA',0)")
            sql.execSQL("INSERT INTO tipos_medicamento VALUES('t','Comprimido',null,'tabletas')")
            sql.execSQL("INSERT INTO medicamentos VALUES('m','t','Demo')")
            sql.execSQL("INSERT INTO recetas VALUES('r','p','medico','2026-01-01','','ACTIVA','2026-01-01T00:00:00Z')")
            sql.execSQL("INSERT INTO item_receta VALUES('i','r','m',null,1,'DIARIA','2026-01-01','2030-12-31','')")
            sql.execSQL("INSERT INTO horas VALUES('h','i','10:00')")
            EstadoNotificaciones.guardarPerfil(contexto, "demo", RolUsuario.PACIENTE, "p")
            EstadoNotificaciones.registrarAviso(contexto, "aviso")
            EstadoNotificaciones.marcarMostrado(contexto, "mostrado")
            WorkManager.getInstance(contexto).enqueueUniquePeriodicWork("revision_citas_periodica",
                ExistingPeriodicWorkPolicy.REPLACE, PeriodicWorkRequestBuilder<RevisionCitasWorker>(15, TimeUnit.MINUTES)
                    .setInitialDelay(1, TimeUnit.DAYS).build()).result.get()
            val futuro = LocalDate.now().plusDays(2).toString()
            Recordatorio.programarRecordatorios(contexto, Cita("c", "p", futuro, "10:00", "Control", EstadoCita.ACEPTADA))
            RecordatorioMedicamento.sincronizar(contexto, listOf(RecordatorioMedicamento.Aviso(
                "i|10:00", "i", "10:00", "Medicamento", "Dosis de prueba", futuro, futuro)))
            assertNotNull(RecordatorioMedicamento.avisoPorId(contexto, "i|10:00"))
            LimpiezaSesionLocal(contexto, db).ejecutar()
            for (tabla in listOf("pacientes", "diagnosticos", "citas", "recetas", "item_receta", "horas", "medicamentos", "tipos_medicamento")) {
                sql.query("SELECT count(*) FROM $tabla").use { it.moveToFirst(); assertEquals(tabla, 0, it.getInt(0)) }
            }
            assertNull(EstadoNotificaciones.leerPerfil(contexto))
            assertTrue(EstadoNotificaciones.programadas(contexto).isEmpty())
            assertFalse(EstadoNotificaciones.avisoRegistrado(contexto, "aviso"))
            assertFalse(EstadoNotificaciones.yaMostrado(contexto, "mostrado"))
            assertNull(RecordatorioMedicamento.avisoPorId(contexto, "i|10:00"))
            assertNull(PendingIntent.getBroadcast(contexto, "c|DIA".hashCode(), Intent(contexto, ReceptorCita::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE))
            assertNull(PendingIntent.getBroadcast(contexto, "i|10:00".hashCode(), Intent(contexto, ReceptorMedicamento::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE))
            assertTrue((contexto.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).activeNotifications.isEmpty())
            val trabajos = WorkManager.getInstance(contexto).getWorkInfosForUniqueWork("revision_citas_periodica").get()
            assertTrue(trabajos.all { it.state.isFinished })
            LimpiezaSesionLocal(contexto, db).ejecutar()
        } finally { db.close() }
    }

    @Test fun cuentaEliminadaODesactivadaDisparaSalidaPeroLaFaltaDeRedNo() = runBlocking {
        assertFalse(comprobarCuentaActual("u", { "u" }) {
            throw FirebaseAuthInvalidUserException("ERROR_USER_NOT_FOUND", "Cuenta eliminada")
        })
        assertFalse(comprobarCuentaActual("u", { "u" }) {
            throw FirebaseAuthInvalidUserException("ERROR_USER_DISABLED", "Cuenta desactivada")
        })
        assertTrue(comprobarCuentaActual("u", { "u" }) { throw IOException("Sin conexión") })
        assertTrue(comprobarCuentaActual("u", { "u" }) { })
        assertFalse(comprobarCuentaActual("u", { null }) { fail("No debe recargar una sesión inexistente") })
        try {
            comprobarCuentaActual("u", { "u" }) { throw CancellationException() }
            fail("Debe respetar la cancelación")
        } catch (_: CancellationException) { }
    }
}
