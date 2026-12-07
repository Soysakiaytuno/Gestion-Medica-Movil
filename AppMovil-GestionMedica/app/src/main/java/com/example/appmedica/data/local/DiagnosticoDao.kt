package com.example.appmedica.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DiagnosticoDao {
    @Insert
    suspend fun insertarTodos(diagnosticos: List<DiagnosticoEntity>)

    @Query("DELETE FROM diagnosticos")
    suspend fun vaciar()

    @Query("SELECT * FROM diagnosticos WHERE pacienteId = :pacienteId ORDER BY fecha DESC, creadoEn DESC, id")
    fun observarPorPaciente(pacienteId: String): Flow<List<DiagnosticoEntity>>
}
