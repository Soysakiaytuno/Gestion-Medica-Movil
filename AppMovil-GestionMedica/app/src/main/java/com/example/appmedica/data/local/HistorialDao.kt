package com.example.appmedica.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** Lectura compuesta: Room consulta ambas tablas dentro de la misma transacción. */
data class PacienteConDiagnosticos(
    @Embedded val paciente: PacienteEntity,
    @Relation(parentColumn = "id", entityColumn = "pacienteId")
    val diagnosticos: List<DiagnosticoEntity>
)

@Dao
interface HistorialDao {
    @Transaction
    @Query("SELECT * FROM pacientes WHERE id = :pacienteId")
    fun observarPorPaciente(pacienteId: String): Flow<PacienteConDiagnosticos?>
}
