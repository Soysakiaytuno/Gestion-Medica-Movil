package com.example.appmedica.viewmodel

import android.database.SQLException
import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appmedica.model.Paciente
import com.example.appmedica.repository.PacienteRepository
import com.example.appmedica.repository.ErrorOperacion
import com.example.appmedica.repository.ResultadoRegistroPaciente
import java.time.LocalDate
import java.time.format.DateTimeParseException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegistroPacienteFormulario(
    val nombre: String = "",
    val apellidoPaterno: String = "",
    val apellidoMaterno: String = "",
    val ci: String = "",
    val fechaNacimiento: String = "",
    val email: String = "",
    val celular: String = ""
)

data class RegistroPacienteEstado(
    val formulario: RegistroPacienteFormulario = RegistroPacienteFormulario(),
    val mensajeError: String = "",
    val guardando: Boolean = false,
    val errores: RegistroPacienteErrores = RegistroPacienteErrores()
)

data class RegistroPacienteErrores(
    val nombre: String? = null,
    val apellidoPaterno: String? = null,
    val ci: String? = null,
    val fechaNacimiento: String? = null,
    val email: String? = null,
    val celular: String? = null
) {
    val hayErrores: Boolean
        get() = listOf(nombre, apellidoPaterno, ci, fechaNacimiento, email, celular).any { it != null }
}

class RegistroViewModel(private val repository: PacienteRepository) : ViewModel() {
    private val estadoMutable = MutableStateFlow(RegistroPacienteEstado())
    val estado = estadoMutable.asStateFlow()
    private var validacionActivada = false

    fun actualizarFormulario(cambio: (RegistroPacienteFormulario) -> RegistroPacienteFormulario) {
        estadoMutable.update {
            val formulario = cambio(it.formulario)
            it.copy(
                formulario = formulario,
                mensajeError = "",
                errores = if (validacionActivada) validarCampos(formulario) else it.errores
            )
        }
    }

    fun guardar(alGuardar: () -> Unit) {
        if (estado.value.guardando) return
        validacionActivada = true
        val paciente = validarFormulario(estado.value.formulario) ?: return
        estadoMutable.update { it.copy(guardando = true, mensajeError = "") }
        viewModelScope.launch {
            try {
                when (repository.registrar(paciente)) {
                    ResultadoRegistroPaciente.GUARDADO -> alGuardar()
                    ResultadoRegistroPaciente.CI_DUPLICADO -> mostrarError("Ya existe un paciente con ese CI.")
                    ResultadoRegistroPaciente.EMAIL_DUPLICADO -> mostrarError("Ya existe un paciente con ese email.")
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: ErrorOperacion) {
                mostrarError(e.message ?: "No se pudo guardar el paciente.")
            } catch (_: SQLException) {
                mostrarError("No se pudo guardar el paciente. Intenta nuevamente.")
            } catch (_: Exception) {
                mostrarError("No se pudo completar el registro. Actualiza antes de reintentar.")
            } finally {
                estadoMutable.update { it.copy(guardando = false) }
            }
        }
    }

    private fun mostrarError(mensaje: String) {
        estadoMutable.update { it.copy(mensajeError = mensaje) }
    }

    private fun validarFormulario(formulario: RegistroPacienteFormulario): Paciente? = with(formulario) {
        val errores = validarCampos(formulario)
        estadoMutable.update { it.copy(errores = errores, mensajeError = "") }
        if (errores.hayErrores) return@with null

        Paciente(
            nombre = nombre.trim(),
            apellidoPaterno = apellidoPaterno.trim(),
            apellidoMaterno = apellidoMaterno.trim(),
            ci = ci.trim(),
            fechaNacimiento = requireNotNull(parsearFecha(fechaNacimiento)),
            email = email.trim(),
            celular = celular.trim(),
            diagnosticos = emptyList()
        )
    }

    private fun validarCampos(formulario: RegistroPacienteFormulario): RegistroPacienteErrores = with(formulario) {
        val fecha = parsearFecha(fechaNacimiento)
        val ciLimpio = ci.trim()
        val celularLimpio = celular.trim()
        val emailLimpio = email.trim()

        RegistroPacienteErrores(
            nombre = if (nombre.isBlank()) "El nombre es obligatorio." else null,
            apellidoPaterno = if (apellidoPaterno.isBlank()) "El primer apellido es obligatorio." else null,
            ci = when {
                ciLimpio.isBlank() -> "El CI es obligatorio."
                ciLimpio.length !in 7..8 || ciLimpio.any { it !in '0'..'9' } ->
                    "El CI debe tener 7 u 8 dígitos, sin signos ni espacios internos."
                else -> null
            },
            fechaNacimiento = when {
                fechaNacimiento.isBlank() -> "La fecha de nacimiento es obligatoria."
                fecha == null -> "Formato de fecha inválido. Usa AAAA-MM-DD (ej. 2006-05-29)."
                fecha.isAfter(LocalDate.now()) -> "La fecha de nacimiento no puede ser futura."
                else -> null
            },
            email = when {
                emailLimpio.isBlank() -> "El email es obligatorio."
                !Patterns.EMAIL_ADDRESS.matcher(emailLimpio).matches() ->
                    "El formato del email no es válido (ej. nombre@correo.com)."
                else -> null
            },
            celular = when {
                celularLimpio.isBlank() -> "El celular es obligatorio."
                celularLimpio.length < 8 || celularLimpio.any { it !in '0'..'9' } ->
                    "El celular debe tener al menos 8 dígitos, sin signos ni espacios internos."
                else -> null
            }
        )
    }

    private fun parsearFecha(texto: String): LocalDate? {
        return try {
            LocalDate.parse(texto.trim())
        } catch (e: DateTimeParseException) {
            null
        }
    }
}
