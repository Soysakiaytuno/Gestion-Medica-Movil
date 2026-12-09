package com.example.appmedica

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.appmedica.data.local.AppDatabase
import com.example.appmedica.data.local.CitaEntity
import com.example.appmedica.data.local.migrations.MIGRACION_2_3
import com.example.appmedica.data.local.migrations.MIGRACION_3_4
import com.example.appmedica.data.local.migrations.MIGRACION_4_5
import com.example.appmedica.data.local.migrations.MIGRACION_5_6
import com.example.appmedica.data.remote.*
import com.example.appmedica.model.*
import com.example.appmedica.repository.*
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CitaRepositoryTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun flujoRemotoFiltrosRespuestaYEliminacion() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val api = ApiMedicaPrueba()
            val almacen = AlmacenMedico(db, { api }, { "token" })
            val repo = CitaRepository(almacen)
            val manana = LocalDate.now().plusDays(1).toString()
            val cita = CitaDto("c1", "pac-1", manana, "10:00", "Control", EstadoCita.PENDIENTE)
            api.respuesta = datosMedicosPrueba(listOf(pacienteRemoto()), listOf(cita))
            repo.guardar(FormularioCita(pacienteId = "pac-1", fecha = manana, hora = "10:00", motivo = "Control"), RolUsuario.MEDICO)
            assertTrue(api.ultimaPeticion is GuardarCitaPeticion)
            assertEquals("c1", repo.observarProxima("pac-1").first()?.id)
            assertNull(repo.observarProxima("otro").first())
            api.fallo = IOException("sin conexión")
            try { repo.eliminar("c1", RolUsuario.MEDICO); fail("Debe fallar") } catch (_: IllegalStateException) {}
            assertEquals("c1", repo.observarAgenda(null, null).first().single().id)
            api.fallo = null
            api.respuesta = api.respuesta.copy(citas = listOf(cita.copy(estado = EstadoCita.ACEPTADA)))
            repo.responder("c1", EstadoCita.ACEPTADA, RolUsuario.PACIENTE)
            assertEquals(ResponderCitaPeticion("c1", EstadoCita.ACEPTADA), api.ultimaPeticion)
            assertTrue(repo.observarAgenda(EstadoCita.PENDIENTE, "pac-1").first().isEmpty())
            assertEquals(1, repo.observarAgenda(EstadoCita.ACEPTADA, "pac-1").first().size)
            api.respuesta = api.respuesta.copy(citas = emptyList())
            repo.eliminar("c1", RolUsuario.MEDICO)
            assertNull(repo.observarCita("c1").first())
        } finally { db.close() }
    }

    @Test fun refrescoEsAtomicoYConservaLaCopiaAnteriorSiElServidorFalla() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val api = ApiMedicaPrueba().apply { respuesta = datosMedicosPrueba(listOf(pacienteRemoto()), emptyList()) }
            val almacen = AlmacenMedico(db, { api }, { "token" })
            almacen.actualizar()
            // Respuesta inconsistente: la FK debe revertir toda la sustitución de caché.
            api.respuesta = datosMedicosPrueba(emptyList(), listOf(CitaDto("c1", "ausente", "2030-01-01", "10:00", "Demo", EstadoCita.PENDIENTE)))
            try { almacen.actualizar(); fail("Debe rechazar la FK") } catch (_: IllegalStateException) {}
            assertEquals("pac-1", db.pacienteDao().observarTodos().first().single().id)
            assertTrue(db.citaDao().observarFiltradas(null, null).first().isEmpty())
            api.respuesta = datosMedicosPrueba(emptyList(), emptyList())
            almacen.actualizar()
            assertTrue(db.pacienteDao().observarTodos().first().isEmpty())
        } finally { db.close() }
    }

    @Test fun rechazoExigeJustificativoYPersisteMotivoRecortadoEnRoom() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val manana = LocalDate.now().plusDays(1).toString()
            val cita = CitaDto("c1", "pac-1", manana, "10:00", "Control", EstadoCita.PENDIENTE)
            val api = ApiMedicaPrueba().apply {
                respuesta = datosMedicosPrueba(listOf(pacienteRemoto()), listOf(cita))
                alResponderCita = { peticion ->
                    datosMedicosPrueba(
                        listOf(pacienteRemoto()),
                        listOf(cita.copy(estado = peticion.p_estado, motivoRechazo = peticion.p_motivo_rechazo))
                    )
                }
            }
            val almacen = AlmacenMedico(db, { api }, { "token" })
            val repo = CitaRepository(almacen)
            almacen.actualizar()
            api.ultimaPeticion = null

            for (invalido in listOf(null, "", "   ", "\n\t  ")) {
                try {
                    repo.responder("c1", EstadoCita.RECHAZADA, RolUsuario.PACIENTE, invalido)
                    fail("Debió bloquear el rechazo con justificativo inválido")
                } catch (error: IllegalArgumentException) {
                    assertEquals("Ingresa un justificativo para rechazar la cita.", error.message)
                }
                assertNull(api.ultimaPeticion)
                val sinCambios = repo.observarCita("c1").first()
                assertEquals(EstadoCita.PENDIENTE, sinCambios?.estado)
                assertNull(sinCambios?.motivoRechazo)
            }

            repo.responder("c1", EstadoCita.RECHAZADA, RolUsuario.PACIENTE, "  No podré asistir hoy  ")
            assertEquals(
                ResponderCitaPeticion("c1", EstadoCita.RECHAZADA, "No podré asistir hoy"),
                api.ultimaPeticion
            )
            val persistida = repo.observarCita("c1").first()
            assertEquals(EstadoCita.RECHAZADA, persistida?.estado)
            assertEquals("No podré asistir hoy", persistida?.motivoRechazo)
        } finally { db.close() }
    }

    @Test fun migracionRoom3a4ConservaCitasExistentesConMotivoRechazoNulo() = runBlocking {
        val dbName = "test-migracion-3-4-${System.nanoTime()}.db"
        context.deleteDatabase(dbName)
        val helperV3 = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pacientes` (`id` TEXT NOT NULL, `nombre` TEXT NOT NULL, `apellidoPaterno` TEXT NOT NULL, `apellidoMaterno` TEXT NOT NULL, `ci` TEXT NOT NULL, `email` TEXT NOT NULL COLLATE NOCASE, `celular` TEXT NOT NULL, `fechaNacimiento` TEXT NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_pacientes_ci` ON `pacientes` (`ci`)")
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_pacientes_email` ON `pacientes` (`email`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `citas` (`id` TEXT NOT NULL, `pacienteId` TEXT NOT NULL, `fecha` TEXT NOT NULL, `hora` TEXT NOT NULL, `motivo` TEXT NOT NULL, `estado` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`pacienteId`) REFERENCES `pacientes`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_citas_pacienteId` ON `citas` (`pacienteId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `diagnosticos` (`id` TEXT NOT NULL, `pacienteId` TEXT NOT NULL, `fecha` TEXT NOT NULL, `titulo` TEXT NOT NULL, `descripcion` TEXT NOT NULL, `version` INTEGER NOT NULL, `creadoEn` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`pacienteId`) REFERENCES `pacientes`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_diagnosticos_pacienteId_fecha` ON `diagnosticos` (`pacienteId`, `fecha`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
                        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'c71fb8078734049faf6fde998604f09b')")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        helperV3.writableDatabase.use { v3 ->
            v3.execSQL("INSERT INTO pacientes VALUES ('pac-1','Ana','López','','12345678','ana@example.com','70012345','2000-01-01')")
            v3.execSQL("INSERT INTO citas VALUES ('c-v3','pac-1','2030-01-01','09:00','Control v3','PENDIENTE')")
        }
        helperV3.close()

        val db = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(MIGRACION_2_3, MIGRACION_3_4, MIGRACION_4_5, MIGRACION_5_6)
            .build()
        try {
            val migrada = db.citaDao().observarPorId("c-v3").first()
            assertNotNull(migrada)
            assertEquals("Control v3", migrada?.motivo)
            assertEquals(EstadoCita.PENDIENTE, migrada?.estado)
            assertNull(migrada?.motivoRechazo)

            db.citaDao().insertarTodas(
                listOf(CitaEntity("c-v4", "pac-1", "2030-01-02", "10:00", "Control v4", EstadoCita.RECHAZADA, "Motivo v4"))
            )
            assertEquals("Motivo v4", db.citaDao().observarPorId("c-v4").first()?.motivoRechazo)
        } finally {
            db.close()
            context.deleteDatabase(dbName)
        }
    }
}
