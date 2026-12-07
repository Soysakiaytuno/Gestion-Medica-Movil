package com.example.appmedica.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.appmedica.data.local.DiagnosticoEntity
import org.json.JSONArray
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

/** Único lector del formato legado; se ejecuta una vez al actualizar la caché v2. */
val MIGRACION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val diagnosticos = mutableListOf<DiagnosticoEntity>()
        db.query("SELECT id, diagnosticos FROM pacientes").use { pacientes ->
            while (pacientes.moveToNext()) {
                val pacienteId = pacientes.getString(0)
                val lista = JSONArray(pacientes.getString(1))
                for (i in 0 until lista.length()) {
                    val d = lista.getJSONObject(i)
                    val fechaLegada = d.getString("fecha")
                    val fecha = runCatching { LocalDate.parse(fechaLegada) }.getOrElse {
                        LocalDate.parse(fechaLegada, DateTimeFormatter.ofPattern("dd/MM/uuuu")
                            .withResolverStyle(ResolverStyle.STRICT))
                    }
                    diagnosticos += DiagnosticoEntity(d.getString("id"), pacienteId,
                        fecha.toString(), d.getString("titulo"), d.getString("descripcion"),
                        d.optInt("version", 1), "")
                }
            }
        }
        // Reconstruir ambas tablas conserva las citas sin desactivar las FK.
        db.execSQL("CREATE TABLE citas_respaldo AS SELECT * FROM citas")
        db.execSQL("DROP TABLE citas")
        db.execSQL("""CREATE TABLE pacientes_v3 (id TEXT NOT NULL PRIMARY KEY, nombre TEXT NOT NULL,
            apellidoPaterno TEXT NOT NULL, apellidoMaterno TEXT NOT NULL, ci TEXT NOT NULL,
            email TEXT NOT NULL COLLATE NOCASE, celular TEXT NOT NULL, fechaNacimiento TEXT NOT NULL)""")
        db.execSQL("""INSERT INTO pacientes_v3 SELECT id,nombre,apellidoPaterno,apellidoMaterno,ci,email,celular,fechaNacimiento
            FROM pacientes ORDER BY rowid""")
        db.execSQL("DROP TABLE pacientes")
        db.execSQL("ALTER TABLE pacientes_v3 RENAME TO pacientes")
        db.execSQL("CREATE UNIQUE INDEX index_pacientes_ci ON pacientes(ci)")
        db.execSQL("CREATE UNIQUE INDEX index_pacientes_email ON pacientes(email)")
        db.execSQL("""CREATE TABLE citas (id TEXT NOT NULL PRIMARY KEY, pacienteId TEXT NOT NULL, fecha TEXT NOT NULL,
            hora TEXT NOT NULL, motivo TEXT NOT NULL, estado TEXT NOT NULL,
            FOREIGN KEY(pacienteId) REFERENCES pacientes(id) ON UPDATE NO ACTION ON DELETE RESTRICT)""")
        db.execSQL("CREATE INDEX index_citas_pacienteId ON citas(pacienteId)")
        db.execSQL("INSERT INTO citas SELECT id,pacienteId,fecha,hora,motivo,estado FROM citas_respaldo")
        db.execSQL("DROP TABLE citas_respaldo")
        db.execSQL("""CREATE TABLE diagnosticos (id TEXT NOT NULL PRIMARY KEY, pacienteId TEXT NOT NULL,
            fecha TEXT NOT NULL, titulo TEXT NOT NULL, descripcion TEXT NOT NULL, version INTEGER NOT NULL,
            creadoEn TEXT NOT NULL, FOREIGN KEY(pacienteId) REFERENCES pacientes(id) ON UPDATE NO ACTION ON DELETE RESTRICT)""")
        db.execSQL("CREATE INDEX index_diagnosticos_pacienteId_fecha ON diagnosticos(pacienteId,fecha)")
        diagnosticos.forEach { d ->
            db.execSQL("INSERT INTO diagnosticos VALUES(?,?,?,?,?,?,?)", arrayOf<Any>(
                d.id, d.pacienteId, d.fecha, d.titulo, d.descripcion, d.version, d.creadoEn))
        }
    }
}
