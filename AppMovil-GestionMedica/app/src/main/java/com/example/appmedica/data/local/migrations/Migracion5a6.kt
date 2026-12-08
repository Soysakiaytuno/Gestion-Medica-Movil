package com.example.appmedica.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Agrega la columna `motivoRechazo` a `citas` para persistir el justificativo
 * obligatorio cuando el paciente rechaza una cita.
 */
val MIGRACION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val tieneColumna = db.query("PRAGMA table_info(citas)").use { cursor ->
            generateSequence { if (cursor.moveToNext()) cursor.getString(1) else null }
                .any { it == "motivoRechazo" }
        }
        if (!tieneColumna) {
            db.execSQL("ALTER TABLE citas ADD COLUMN motivoRechazo TEXT")
        }
    }
}
