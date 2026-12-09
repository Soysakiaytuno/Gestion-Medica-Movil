package com.example.appmedica

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.example.appmedica.data.local.*
import com.example.appmedica.data.local.migrations.MIGRACION_2_3
import com.example.appmedica.data.local.migrations.MIGRACION_3_4
import com.example.appmedica.data.local.migrations.MIGRACION_4_5
import com.example.appmedica.data.local.migrations.MIGRACION_5_6
import com.example.appmedica.data.remote.*
import com.example.appmedica.repository.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class DiagnosticoPersistenciaTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun migraVersionDosSinPerderPacientesCitasNiDiagnosticos() = runBlocking {
        val nombre = "migracion-diagnosticos-${java.util.UUID.randomUUID()}.db"
        val anterior = FrameworkSQLiteOpenHelperFactory().create(SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(nombre).callback(object : SupportSQLiteOpenHelper.Callback(2) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("""CREATE TABLE pacientes(id TEXT NOT NULL PRIMARY KEY, nombre TEXT NOT NULL,
                        apellidoPaterno TEXT NOT NULL, apellidoMaterno TEXT NOT NULL, ci TEXT NOT NULL,
                        email TEXT NOT NULL COLLATE NOCASE, celular TEXT NOT NULL, diagnosticos TEXT NOT NULL,
                        fechaNacimiento TEXT NOT NULL)""")
                    db.execSQL("CREATE UNIQUE INDEX index_pacientes_ci ON pacientes(ci)")
                    db.execSQL("CREATE UNIQUE INDEX index_pacientes_email ON pacientes(email)")
                    db.execSQL("""CREATE TABLE citas(id TEXT NOT NULL PRIMARY KEY, pacienteId TEXT NOT NULL,
                        fecha TEXT NOT NULL, hora TEXT NOT NULL, motivo TEXT NOT NULL, estado TEXT NOT NULL,
                        FOREIGN KEY(pacienteId) REFERENCES pacientes(id) ON DELETE RESTRICT)""")
                    db.execSQL("CREATE INDEX index_citas_pacienteId ON citas(pacienteId)")
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }).build())
        try {
            val db = anterior.writableDatabase
            val legado = """[{"id":"d1","fecha":"01/01/2026","titulo":"Control","descripcion":"Línea uno\nLínea dos", "version":3},
                {"id":"d2","fecha":"2026-02-01","titulo":"Seguimiento","descripcion":"Consulta"}]"""
            db.execSQL("INSERT INTO pacientes VALUES(?,?,?,?,?,?,?,?,?)", arrayOf("p", "Ana", "López", "", "12345678",
                "ana@example.com", "70000000", legado, "2000-01-01"))
            db.execSQL("INSERT INTO pacientes VALUES(?,?,?,?,?,?,?,?,?)", arrayOf("otro", "Otro", "Paciente", "", "87654321",
                "otro@example.com", "70000001", "[]", "2000-01-01"))
            db.execSQL("INSERT INTO citas VALUES('c','p','2026-12-24','10:00','Control','PENDIENTE')")
        } finally { anterior.close() }
        val migrada = Room.databaseBuilder(context, AppDatabase::class.java, nombre)
            .addMigrations(MIGRACION_2_3, MIGRACION_3_4, MIGRACION_4_5, MIGRACION_5_6).build()
        try {
            val historial = HistorialRepository(migrada).observarPorPaciente("p").first()!!
            assertEquals("Ana", historial.paciente.nombre)
            assertEquals(listOf("d2", "d1"), historial.diagnosticos.map { it.id })
            assertEquals(3, historial.diagnosticos.last().version)
            assertEquals("2026-01-01", historial.diagnosticos.last().fecha)
            assertEquals("Línea uno\nLínea dos", historial.diagnosticos.last().descripcion)
            assertEquals(1, historial.diagnosticos.first().version)
            assertTrue(HistorialRepository(migrada).observarPorPaciente("otro").first()!!.diagnosticos.isEmpty())
            assertEquals("c", migrada.citaDao().observarPorId("c").first()!!.id)
            migrada.openHelper.writableDatabase.query("PRAGMA table_info(pacientes)").use { columnas ->
                val nombres = mutableListOf<String>()
                while (columnas.moveToNext()) nombres += columnas.getString(1)
                assertFalse(nombres.contains("diagnosticos"))
            }
            migrada.openHelper.writableDatabase.query("PRAGMA foreign_key_check").use { assertFalse(it.moveToFirst()) }
        } finally { migrada.close(); context.deleteDatabase(nombre) }
    }

    @Test fun sincronizaTablasSeparadasAislaPacientesYRevierteUnaInstantaneaInvalida() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val api = ApiMedicaPrueba()
            val p = pacienteRemoto()
            val otro = pacienteRemoto("otro", "87654321")
            val d1 = DiagnosticoDto("d1", p.id, "2026-01-01", "Anterior", "Texto", 2, "2026-01-01T00:00:00Z")
            val d2 = d1.copy(id = "d2", fecha = "2026-02-01", titulo = "Reciente")
            val ajeno = d1.copy(id = "ajeno", pacienteId = otro.id)
            api.respuesta = datosMedicosPrueba(listOf(p, otro), emptyList(), listOf(d1, ajeno, d2))
            val almacen = AlmacenMedico(db, { api }, { "token" })
            almacen.actualizar()
            val repository = DiagnosticoRepository(almacen)
            assertEquals(listOf("d2", "d1"), repository.observarPorPaciente(p.id).first().map { it.id })
            assertEquals(listOf("ajeno"), repository.observarPorPaciente(otro.id).first().map { it.id })
            api.respuesta = datosMedicosPrueba(listOf(p.copy(nombre = "No debe quedar")), emptyList(),
                listOf(d1.copy(pacienteId = "no-existe")))
            try { almacen.actualizar(); fail("Debió rechazar un diagnóstico sin paciente") }
            catch (_: ErrorOperacion) { }
            assertEquals("Paciente", PacienteRepository(almacen).observarPaciente(p.id).first()!!.nombre)
            assertEquals(2, repository.observarPorPaciente(p.id).first().size)
            assertNotNull(PacienteRepository(almacen).observarPaciente(otro.id).first())
            val respuestaExistente = """{"pacientes":[{"id":"pac-1","nombre":"Paciente","apellido_paterno":"Demo",
                "apellido_materno":"Prueba","ci":"12345678","email":"pac-1@example.com","celular":"70012345",
                "fecha_nacimiento":"2000-02-29","diagnosticos":[{"id":"d1","fecha":"2026-01-01",
                "titulo":"Desde el servidor existente","descripcion":"Consulta","version":2}]}],"citas":[],
                "tipos_medicamento":[],"medicamentos":[],"recetas":[]}"""
            api.respuesta = SupabaseJson.gson.fromJson(respuestaExistente, DatosMedicosDto::class.java)
            almacen.actualizar()
            assertEquals("Desde el servidor existente", repository.observarPorPaciente(p.id).first().single().titulo)
            assertEquals(2, repository.observarPorPaciente(p.id).first().single().version)
            api.respuesta = datosMedicosPrueba(listOf(p), emptyList(), listOf(d2))
            almacen.actualizar()
            assertEquals(listOf("d2"), repository.observarPorPaciente(p.id).first().map { it.id })
            assertTrue(repository.observarPorPaciente(otro.id).first().isEmpty())
        } finally { db.close() }
    }
}
