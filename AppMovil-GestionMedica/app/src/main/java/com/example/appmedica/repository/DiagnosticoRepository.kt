package com.example.appmedica.repository

import com.example.appmedica.data.local.DiagnosticoEntity
import com.example.appmedica.data.remote.EditarDiagnosticoPeticion
import com.example.appmedica.data.remote.GuardarDiagnosticoPeticion
import com.example.appmedica.model.Diagnostico
import kotlinx.coroutines.flow.map

class DiagnosticoRepository(private val almacen: AlmacenMedico) {
    fun observarPorPaciente(pacienteId: String) = almacen.database.diagnosticoDao()
        .observarPorPaciente(pacienteId).map { lista -> lista.map { it.toDominio() } }

    suspend fun registrar(pacienteId: String, diagnostico: Diagnostico) {
        val peticion = with(diagnostico) {
            GuardarDiagnosticoPeticion(id, pacienteId, fecha, titulo, descripcion)
        }
        almacen.ejecutar { guardarDiagnostico(it, peticion) }
    }

    suspend fun editar(pacienteId: String, diagnostico: Diagnostico) {
        val peticion = with(diagnostico) {
            EditarDiagnosticoPeticion(id, pacienteId, fecha, titulo, descripcion, version)
        }
        almacen.ejecutar { editarDiagnostico(it, peticion) }
    }
}

internal fun DiagnosticoEntity.toDominio() = Diagnostico(id, fecha, titulo, descripcion, version)
