package com.example.appmedica.data.remote

import com.example.appmedica.data.local.DiagnosticoEntity
import com.google.gson.annotations.SerializedName

data class DiagnosticoDto(
    val id: String,
    @SerializedName("paciente_id") val pacienteId: String,
    val fecha: String,
    val titulo: String,
    val descripcion: String,
    val version: Int,
    @SerializedName("creado_en") val creadoEn: String
) {
    fun toEntity() = DiagnosticoEntity(id, pacienteId, fecha, titulo, descripcion, version, creadoEn)
}

data class GuardarDiagnosticoPeticion(val p_id: String, val p_paciente_id: String,
    val p_fecha: String, val p_titulo: String, val p_descripcion: String)

data class EditarDiagnosticoPeticion(val p_id: String, val p_paciente_id: String,
    val p_fecha: String, val p_titulo: String, val p_descripcion: String, val p_version: Int)
