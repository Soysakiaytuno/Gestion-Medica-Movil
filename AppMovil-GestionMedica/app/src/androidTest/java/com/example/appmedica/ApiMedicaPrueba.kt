package com.example.appmedica

import com.example.appmedica.data.remote.*

fun datosMedicosPrueba(pacientes: List<PacienteDto>, citas: List<CitaDto>,
    diagnosticos: List<DiagnosticoDto> = emptyList()) = DatosMedicosDto(pacientes, citas, diagnosticos,
        tiposMedicamento = emptyList(), medicamentos = emptyList(), recetas = emptyList())

class ApiMedicaPrueba : SupabaseApi {
    var respuesta = datosMedicosPrueba(emptyList(), emptyList())
    var fallo: Exception? = null
    var ultimaPeticion: Any? = null
    var ultimoToken = ""
    var alGuardarPaciente: ((GuardarPacientePeticion) -> DatosMedicosDto)? = null
    private fun responder(token: String, body: Any? = null): DatosMedicosDto {
        ultimoToken = token
        ultimaPeticion = body
        fallo?.let { throw it }
        return respuesta
    }
    override suspend fun datos(token: String, body: Map<String, String>) = responder(token)
    var alEditarDiagnostico: ((EditarDiagnosticoPeticion) -> DatosMedicosDto)? = null
    override suspend fun editarDiagnostico(token: String, body: EditarDiagnosticoPeticion): DatosMedicosDto {
        alEditarDiagnostico?.let { respuesta = it(body) }
        return responder(token, body)
    }
    var alGuardarDiagnostico: ((GuardarDiagnosticoPeticion) -> DatosMedicosDto)? = null
    override suspend fun guardarDiagnostico(token: String, body: GuardarDiagnosticoPeticion): DatosMedicosDto {
        alGuardarDiagnostico?.let { respuesta = it(body) }
        return responder(token, body)
    }
    override suspend fun guardarPaciente(token: String, body: GuardarPacientePeticion): DatosMedicosDto {
        alGuardarPaciente?.let { respuesta = it(body) }
        return responder(token, body)
    }
    override suspend fun guardarCita(token: String, body: GuardarCitaPeticion) = responder(token, body)
    var alResponderCita: ((ResponderCitaPeticion) -> DatosMedicosDto)? = null
    override suspend fun responderCita(token: String, body: ResponderCitaPeticion): DatosMedicosDto {
        alResponderCita?.let { respuesta = it(body) }
        return responder(token, body)
    }
    override suspend fun eliminarCita(token: String, body: EliminarPeticion) = responder(token, body)
    override suspend fun guardarMedicamento(token: String, body: GuardarMedicamentoPeticion) = responder(token, body)
    override suspend fun guardarReceta(token: String, body: GuardarRecetaPeticion) = responder(token, body)
    override suspend fun cambiarEstadoReceta(token: String, body: CambiarEstadoRecetaPeticion) = responder(token, body)
    override suspend fun eliminarReceta(token: String, body: EliminarPeticion) = responder(token, body)
    override suspend fun vincularCuenta(token: String, body: Map<String, String>): CuentaPacienteDto {
        responder(token, body)
        error("Vinculación de cuenta no configurada en esta prueba.")
    }
}

fun pacienteRemoto(id: String = "pac-1", ci: String = "12345678") = PacienteDto(
    id, "Paciente", "Demo", "Prueba", ci, "$id@example.com", "70012345", "2000-02-29")
