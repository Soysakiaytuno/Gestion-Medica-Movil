package com.example.appmedica.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Pone al día la columna `notificado` de las citas, que llegó con los
 * recordatorios de citas sin subir la versión de la base. Según cuándo se
 * instalara la app, una base en la versión anterior puede tenerla o no, así
 * que se agrega solo si falta.
 */
val MIGRACION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // La reparación local anterior también usó v4, pero aún sin tablas de recetas.
        // Este paso es idempotente y conserva el catálogo y las recetas si ya existen.
        MIGRACION_3_4.migrate(db)
        val tieneColumna = db.query("PRAGMA table_info(citas)").use { cursor ->
            generateSequence { if (cursor.moveToNext()) cursor.getString(1) else null }
                .any { it == "notificado" }
        }
        if (!tieneColumna) {
            db.execSQL("ALTER TABLE citas ADD COLUMN notificado INTEGER NOT NULL DEFAULT 0")
        }
    }
}
