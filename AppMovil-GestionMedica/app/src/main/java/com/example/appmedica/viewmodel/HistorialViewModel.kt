package com.example.appmedica.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appmedica.model.Diagnostico
import com.example.appmedica.data.remote.EditarDiagnosticoPeticion
import com.example.appmedica.model.Paciente
import com.example.appmedica.repository.PacienteRepository
import com.example.appmedica.model.FormularioDiagnostico
import com.example.appmedica.model.ErroresDiagnostico
import com.example.appmedica.model.validarDiagnostico
import com.example.appmedica.data.remote.GuardarDiagnosticoPeticion
import com.example.appmedica.repository.ErrorOperacion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

class HistorialViewModel(private val repository: PacienteRepository, private val pacienteId: String?,
    private val esMedico: Boolean = false) : ViewModel() {
    private val mutableRegistro = MutableStateFlow(RegistroDiagnosticoEstado())
    val registro = mutableRegistro.asStateFlow()

    fun abrirRegistro() {
        if (esMedico && !registro.value.guardando) mutableRegistro.value = RegistroDiagnosticoEstado(abierto = true)
    }
    fun abrirEdicion(diagnostico: Diagnostico) {
        if (!esMedico || registro.value.guardando) return
        val actual = paciente.value?.diagnosticos?.find { it.id == diagnostico.id } ?: return
        mutableRegistro.value = RegistroDiagnosticoEstado(abierto = true, editando = true,
            versionOriginal = actual.version,
            formulario = FormularioDiagnostico(actual.id, actual.fecha, actual.titulo, actual.descripcion))
    }
    fun cerrarRegistro() {
        if (!registro.value.guardando) mutableRegistro.value = RegistroDiagnosticoEstado()
    }
    fun actualizarFormulario(cambio: (FormularioDiagnostico) -> FormularioDiagnostico) {
        if (registro.value.guardando) return
        mutableRegistro.update {
            val formulario = cambio(it.formulario)
            val ficha = paciente.value
            val errores = if (it.errores.hayErrores && ficha != null)
                validarDiagnostico(formulario, ficha.fechaNacimiento) else ErroresDiagnostico()
            it.copy(formulario = formulario, errores = errores, mensajeError = "")
        }
    }
    fun guardarDiagnostico() {
        val actual = registro.value
        val ficha = paciente.value ?: return
        if (!esMedico || !actual.abierto || actual.guardando || pacienteId == null) return
        val errores = validarDiagnostico(actual.formulario, ficha.fechaNacimiento)
        mutableRegistro.update { it.copy(errores = errores, mensajeError = "") }
        if (errores.hayErrores) return
        mutableRegistro.update { it.copy(guardando = true) }
        viewModelScope.launch {
            try {
                val f = actual.formulario
                if (actual.editando) {
                    repository.editarDiagnostico(EditarDiagnosticoPeticion(f.id, pacienteId,
                        f.fecha.trim(), f.titulo.trim(), f.descripcion.trim(), actual.versionOriginal))
                } else {
                    repository.registrarDiagnostico(GuardarDiagnosticoPeticion(f.id, pacienteId,
                        f.fecha.trim(), f.titulo.trim(), f.descripcion.trim()))
                }
                mutableRegistro.value = RegistroDiagnosticoEstado()
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) {
                mutableRegistro.update { it.copy(guardando = false,
                    mensajeError = (e as? ErrorOperacion)?.message ?: "No se pudo guardar el diagnóstico. Actualiza el historial antes de reintentar.") }
            }
        }
    }

    val paciente: StateFlow<Paciente?> = (pacienteId?.let(repository::observarPaciente) ?: flowOf(null))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

data class RegistroDiagnosticoEstado(
    val abierto: Boolean = false,
    val editando: Boolean = false,
    val versionOriginal: Int = 1,
    val formulario: FormularioDiagnostico = FormularioDiagnostico(),
    val errores: ErroresDiagnostico = ErroresDiagnostico(),
    val mensajeError: String = "",
    val guardando: Boolean = false
)
