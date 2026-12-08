package com.example.appmedica.data.remote

import com.example.appmedica.data.local.CitaEntity
import com.example.appmedica.data.local.PacienteEntity
import com.example.appmedica.model.EstadoCita
import com.google.gson.annotations.SerializedName
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

data class PacienteDto(
    val id: String,
    val nombre: String,
    @SerializedName("apellido_paterno") val apellidoPaterno: String,
    @SerializedName("apellido_materno") val apellidoMaterno: String,
    val ci: String,
    val email: String,
    val celular: String,
    @SerializedName("fecha_nacimiento") val fechaNacimiento: String
) {
    fun toEntity() = PacienteEntity(id, nombre, apellidoPaterno, apellidoMaterno, ci, email,
        celular, fechaNacimiento)
}

data class CitaDto(
    val id: String,
    @SerializedName("paciente_id") val pacienteId: String,
    val fecha: String,
    val hora: String,
    val motivo: String,
    val estado: EstadoCita,
    @SerializedName("motivo_rechazo") val motivoRechazo: String? = null
) {
    fun toEntity() = CitaEntity(id, pacienteId, fecha, hora, motivo, estado, motivoRechazo)
}

data class DatosMedicosDto(val pacientes: List<PacienteDto>, val citas: List<CitaDto>,
    val diagnosticos: List<DiagnosticoDto> = emptyList(),
    @SerializedName("servidor_ahora") val servidorAhora: String? = null,
    @SerializedName("tipos_medicamento") val tiposMedicamento: List<TipoMedicamentoDto>? = null,
    val medicamentos: List<CatalogoMedicamentoDto>? = null,
    val recetas: List<RecetaDto>? = null)
data class GuardarPacientePeticion(val p_paciente: PacienteDto)
data class EliminarPeticion(val p_id: String)
data class GuardarCitaPeticion(val p_id: String?, val p_paciente_id: String,
    val p_fecha: String, val p_hora: String, val p_motivo: String)
data class ResponderCitaPeticion(
    val p_id: String,
    val p_estado: EstadoCita,
    val p_motivo_rechazo: String? = null
)

data class CuentaPacienteDto(
    @SerializedName("paciente_id") val pacienteId: String,
    val nombre: String
)

interface SupabaseApi {
    @POST("functions/v1/api-medica/editar_diagnostico")
    suspend fun editarDiagnostico(@Header("Authorization") token: String,
        @Body body: EditarDiagnosticoPeticion): DatosMedicosDto

    @POST("functions/v1/api-medica/guardar_diagnostico")
    suspend fun guardarDiagnostico(@Header("Authorization") token: String,
        @Body body: GuardarDiagnosticoPeticion): DatosMedicosDto

    @POST("functions/v1/api-medica/datos_medicos")
    suspend fun datos(@Header("Authorization") token: String, @Body body: Map<String, String> = emptyMap()): DatosMedicosDto

    @POST("functions/v1/api-medica/guardar_paciente")
    suspend fun guardarPaciente(@Header("Authorization") token: String, @Body body: GuardarPacientePeticion): DatosMedicosDto

    @POST("functions/v1/api-medica/guardar_cita")
    suspend fun guardarCita(@Header("Authorization") token: String, @Body body: GuardarCitaPeticion): DatosMedicosDto

    @POST("functions/v1/api-medica/responder_cita")
    suspend fun responderCita(@Header("Authorization") token: String, @Body body: ResponderCitaPeticion): DatosMedicosDto

    @POST("functions/v1/api-medica/eliminar_cita")
    suspend fun eliminarCita(@Header("Authorization") token: String, @Body body: EliminarPeticion): DatosMedicosDto

    @POST("functions/v1/api-medica/guardar_medicamento")
    suspend fun guardarMedicamento(@Header("Authorization") token: String,
        @Body body: GuardarMedicamentoPeticion): DatosMedicosDto

    @POST("functions/v1/api-medica/guardar_receta")
    suspend fun guardarReceta(@Header("Authorization") token: String,
        @Body body: GuardarRecetaPeticion): DatosMedicosDto

    @POST("functions/v1/api-medica/cambiar_estado_receta")
    suspend fun cambiarEstadoReceta(@Header("Authorization") token: String,
        @Body body: CambiarEstadoRecetaPeticion): DatosMedicosDto

    @POST("functions/v1/api-medica/eliminar_receta")
    suspend fun eliminarReceta(@Header("Authorization") token: String,
        @Body body: EliminarPeticion): DatosMedicosDto

    @POST("functions/v1/api-medica/vincular_cuenta")
    suspend fun vincularCuenta(@Header("Authorization") token: String, @Body body: Map<String, String> = emptyMap()): CuentaPacienteDto
}
