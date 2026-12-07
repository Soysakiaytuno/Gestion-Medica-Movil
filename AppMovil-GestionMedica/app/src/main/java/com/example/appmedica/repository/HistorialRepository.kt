package com.example.appmedica.repository

import com.example.appmedica.data.local.AppDatabase
import com.example.appmedica.data.local.DiagnosticoEntity
import com.example.appmedica.model.HistorialPaciente
import kotlinx.coroutines.flow.map

class HistorialRepository(database: AppDatabase) {
    private val dao = database.historialDao()
    fun observarPorPaciente(pacienteId: String) = dao.observarPorPaciente(pacienteId).map { historial ->
        historial?.let {
            HistorialPaciente(it.paciente.toDominio(), it.diagnosticos.sortedWith(
                compareByDescending<DiagnosticoEntity> { d -> d.fecha }
                    .thenByDescending { d -> d.creadoEn }.thenBy { d -> d.id }
            ).map { d -> d.toDominio() })
        }
    }
}
