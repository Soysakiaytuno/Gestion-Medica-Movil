package com.example.appmedica.data.local.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Agrega el catálogo de medicamentos y las recetas con sus horarios.
 * No hay datos previos que convertir: estas tablas son caché del servidor y se
 * llenan en la siguiente sincronización.
 */
val MIGRACION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""CREATE TABLE IF NOT EXISTS `tipos_medicamento` (`id` TEXT NOT NULL,
            `nombre` TEXT NOT NULL, `unidadConcentracion` TEXT, `unidadCantidad` TEXT NOT NULL,
            PRIMARY KEY(`id`))""")

        db.execSQL("""CREATE TABLE IF NOT EXISTS `medicamentos` (`id` TEXT NOT NULL,
            `tipoId` TEXT NOT NULL, `nombre` TEXT NOT NULL, PRIMARY KEY(`id`),
            FOREIGN KEY(`tipoId`) REFERENCES `tipos_medicamento`(`id`)
            ON UPDATE NO ACTION ON DELETE RESTRICT )""")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_medicamentos_tipoId` ON `medicamentos` (`tipoId`)")

        db.execSQL("""CREATE TABLE IF NOT EXISTS `recetas` (`id` TEXT NOT NULL,
            `pacienteId` TEXT NOT NULL, `medicoUid` TEXT NOT NULL, `fecha` TEXT NOT NULL,
            `notas` TEXT NOT NULL, `estado` TEXT NOT NULL, `creadoEn` TEXT NOT NULL,
            PRIMARY KEY(`id`), FOREIGN KEY(`pacienteId`) REFERENCES `pacientes`(`id`)
            ON UPDATE NO ACTION ON DELETE RESTRICT )""")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_recetas_pacienteId` ON `recetas` (`pacienteId`)")

        db.execSQL("""CREATE TABLE IF NOT EXISTS `item_receta` (`id` TEXT NOT NULL,
            `recetaId` TEXT NOT NULL, `medicamentoId` TEXT NOT NULL, `concentracion` REAL,
            `cantidad` REAL NOT NULL, `frecuencia` TEXT NOT NULL, `fechaInicio` TEXT NOT NULL,
            `fechaFin` TEXT NOT NULL, `notas` TEXT NOT NULL, PRIMARY KEY(`id`),
            FOREIGN KEY(`recetaId`) REFERENCES `recetas`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE ,
            FOREIGN KEY(`medicamentoId`) REFERENCES `medicamentos`(`id`)
            ON UPDATE NO ACTION ON DELETE RESTRICT )""")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_item_receta_recetaId` ON `item_receta` (`recetaId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_item_receta_medicamentoId` ON `item_receta` (`medicamentoId`)")

        db.execSQL("""CREATE TABLE IF NOT EXISTS `horas` (`id` TEXT NOT NULL,
            `itemRecetaId` TEXT NOT NULL, `hora` TEXT NOT NULL, PRIMARY KEY(`id`),
            FOREIGN KEY(`itemRecetaId`) REFERENCES `item_receta`(`id`)
            ON UPDATE NO ACTION ON DELETE CASCADE )""")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_horas_itemRecetaId` ON `horas` (`itemRecetaId`)")
    }
}
