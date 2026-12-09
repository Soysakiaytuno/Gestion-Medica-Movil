package com.example.appmedica

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.appmedica.data.local.AppDatabase
import com.example.appmedica.data.local.migrations.*
import org.junit.Assert.*
import org.junit.Test

class MigracionCacheV4Test {
    @Test fun admiteV4DeReparacionSinCatalogo() = verificar(false)
    @Test fun conservaV4ConRecetasYHorarios() = verificar(true)

    private fun verificar(conCatalogo: Boolean) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val nombre = "cache-v4-prueba-${java.util.UUID.randomUUID()}.db"
        val inicial = Room.databaseBuilder(context, AppDatabase::class.java, nombre).build()
        inicial.openHelper.writableDatabase.apply {
            execSQL("INSERT INTO pacientes VALUES('p','Ana','Ríos','','1234567','demo@example.org','70000000','2000-01-01')")
            execSQL("INSERT INTO citas(id,pacienteId,fecha,hora,motivo,estado,notificado) VALUES('c','p','2030-01-01','10:00','Control','ACEPTADA',1)")
            execSQL("INSERT INTO diagnosticos VALUES('d','p','2026-01-01','Control','Descripción',1,'')")
            if (conCatalogo) {
                execSQL("INSERT INTO tipos_medicamento VALUES('t','Tableta','mg','tableta')")
                execSQL("INSERT INTO medicamentos VALUES('m','t','Demo')")
                execSQL("INSERT INTO recetas VALUES('r','p','medico','2026-01-01','','ACTIVA','')")
                execSQL("INSERT INTO item_receta VALUES('i','r','m',10,1,'DIARIA','2026-01-01','2030-01-01','')")
                execSQL("INSERT INTO horas VALUES('h','i','10:00')")
            }
        }
        inicial.close()
        val anterior = SQLiteDatabase.openDatabase(context.getDatabasePath(nombre).path, null, SQLiteDatabase.OPEN_READWRITE)
        anterior.execSQL("ALTER TABLE citas DROP COLUMN motivoRechazo")
        if (conCatalogo) anterior.execSQL("ALTER TABLE citas DROP COLUMN notificado")
        else listOf("horas","item_receta","recetas","medicamentos","tipos_medicamento").forEach {
            anterior.execSQL("DROP TABLE $it")
        }
        anterior.execSQL("PRAGMA user_version=4")
        anterior.execSQL("UPDATE room_master_table SET identity_hash='v4-historica' WHERE id=42")
        anterior.close()
        val actualizada = Room.databaseBuilder(context, AppDatabase::class.java, nombre)
            .addMigrations(MIGRACION_4_5, MIGRACION_5_6).build()
        try {
            val db = actualizada.openHelper.writableDatabase
            assertEquals(6, db.version)
            for (tabla in listOf("pacientes","citas","diagnosticos")) {
                db.query("SELECT count(*) FROM $tabla").use { it.moveToFirst(); assertEquals(1,it.getInt(0)) }
            }
            for (tabla in listOf("tipos_medicamento","medicamentos","recetas","item_receta","horas")) {
                db.query("SELECT count(*) FROM $tabla").use { it.moveToFirst(); assertEquals(if(conCatalogo) 1 else 0,it.getInt(0)) }
            }
            db.query("SELECT notificado,estado,motivoRechazo FROM citas WHERE id='c'").use {
                it.moveToFirst()
                assertEquals(if(conCatalogo) 0 else 1,it.getInt(0))
                assertEquals("ACEPTADA",it.getString(1))
                assertTrue(it.isNull(2))
            }
            db.query("PRAGMA foreign_key_check").use { assertFalse(it.moveToFirst()) }
        } finally {
            actualizada.close()
            context.deleteDatabase(nombre)
        }
    }
}
