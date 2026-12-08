package com.example.appmedica.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.appmedica.data.local.migrations.MIGRACION_2_3
import com.example.appmedica.data.local.migrations.MIGRACION_3_4
import com.example.appmedica.data.local.migrations.MIGRACION_4_5
import com.example.appmedica.data.local.migrations.MIGRACION_5_6

@Database(entities = [PacienteEntity::class, CitaEntity::class, DiagnosticoEntity::class,
    TipoMedicamentoEntity::class, MedicamentoEntity::class, RecetaEntity::class,
    ItemRecetaEntity::class, HoraEntity::class], version = 6)
abstract class AppDatabase : RoomDatabase() {
    abstract fun pacienteDao(): PacienteDao
    abstract fun citaDao(): CitaDao
    abstract fun diagnosticoDao(): DiagnosticoDao
    abstract fun historialDao(): HistorialDao
    abstract fun catalogoDao(): CatalogoDao
    abstract fun recetaDao(): RecetaDao

    companion object {
        fun paraSesion(contexto: Context, claveSesion: String): AppDatabase {
            val hash = java.security.MessageDigest.getInstance("SHA-256")
                .digest(claveSesion.toByteArray()).joinToString("") { "%02x".format(it) }
            return Room.databaseBuilder(contexto.applicationContext, AppDatabase::class.java,
                "cache-medica-$hash.db").addMigrations(MIGRACION_2_3, MIGRACION_3_4, MIGRACION_4_5, MIGRACION_5_6).build()
        }
    }
}