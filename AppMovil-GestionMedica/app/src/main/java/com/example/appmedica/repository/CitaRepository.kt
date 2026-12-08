package com.example.appmedica.repository

import com.example.appmedica.data.remote.*
import com.example.appmedica.data.local.CitaEntity
import com.example.appmedica.model.Cita
import com.example.appmedica.model.EstadoCita
import com.example.appmedica.model.FormularioCita
import com.example.appmedica.model.RolUsuario
import com.example.appmedica.model.validarCita
import com.example.appmedica.model.validarJustificativoRechazo
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import com.example.appmedica.model.filtrarAgenda

// Las validaciones locales ayudan a la UI; el servidor comprueba los permisos y el estado.
class CitaRepository(
    private val almacen: AlmacenMedico,
    private val instantes: Flow<LocalDateTime> = flow {
        while (true) {
            emit(almacen.reloj.ahora())
            delay(1_000)
        }
    }
) {
    private val dao = almacen.database.citaDao()
    fun observarCita(id: String) = dao.observarPorId(id).map { it?.toDominio() }
    fun observarAgenda(estado: EstadoCita?, pacienteId: String?) =
        combine(dao.observarFiltradas(estado, pacienteId), instantes) { lista, ahora ->
            filtrarAgenda(lista.map { it.toDominio() }, estado, ahora)
        }

    fun observarProxima(pacienteId: String? = null) =
        observarAgenda(null, pacienteId).map { lista -> lista.firstOrNull { it.estado != EstadoCita.RECHAZADA } }

    suspend fun guardar(formulario: FormularioCita, rol: RolUsuario) {
        require(rol == RolUsuario.MEDICO) { "Solo el médico puede guardar citas." }
        validarCita(formulario)?.let { throw IllegalArgumentException(it) }
        val fecha = formulario.fecha.trim()
        val hora = formulario.hora.trim()
        val motivo = formulario.motivo.trim()
        almacen.ejecutar {
            guardarCita(it, GuardarCitaPeticion(formulario.id, formulario.pacienteId, fecha, hora, motivo))
        }
    }

    suspend fun responder(id: String, estado: EstadoCita, rol: RolUsuario, justificativo: String? = null) {
        require(rol == RolUsuario.PACIENTE) { "Solo el paciente puede responder sus citas." }
        require(estado == EstadoCita.ACEPTADA || estado == EstadoCita.RECHAZADA) { "Respuesta inválida." }
        val motivoRechazo = if (estado == EstadoCita.RECHAZADA) {
            validarJustificativoRechazo(justificativo)?.let { throw IllegalArgumentException(it) }
            justificativo!!.trim()
        } else {
            null
        }
        // El pacienteId real se obtiene del perfil del servidor, nunca del cuerpo de la petición.
        almacen.ejecutar { responderCita(it, ResponderCitaPeticion(id, estado, motivoRechazo)) }
        if (estado == EstadoCita.ACEPTADA && dao.observarPorId(id).first()?.estado == EstadoCita.RECHAZADA) {
            throw ErrorOperacion("La cita venció y el servidor la rechazó automáticamente.")
        }
    }

    suspend fun eliminar(id: String, rol: RolUsuario) {
        require(rol == RolUsuario.MEDICO) { "Solo el médico puede eliminar citas." }
        almacen.ejecutar { eliminarCita(it, EliminarPeticion(id)) }
    }
}

private fun CitaEntity.toDominio() = Cita(
    id = id,
    pacienteId = pacienteId,
    fecha = fecha,
    hora = hora,
    motivo = motivo,
    estado = estado,
    motivoRechazo = motivoRechazo,
    notificado = notificado
)
