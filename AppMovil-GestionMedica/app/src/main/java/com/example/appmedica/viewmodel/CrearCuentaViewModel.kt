package com.example.appmedica.viewmodel

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appmedica.repository.AuthRepository
import com.example.appmedica.repository.ErrorOperacion
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val MINIMO_CONTRASENA = 8

data class CrearCuentaFormulario(
    val correo: String = "",
    val contrasena: String = "",
    val confirmacion: String = ""
)

data class CrearCuentaEstado(
    val formulario: CrearCuentaFormulario = CrearCuentaFormulario(),
    val mensajeError: String = "",
    val registrando: Boolean = false,
    // Correo al que se envió la verificación; vacío mientras no se cree la cuenta
    val correoEnviado: String = ""
)

class CrearCuentaViewModel(
    private val repository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val estadoMutable = MutableStateFlow(CrearCuentaEstado())
    val estado = estadoMutable.asStateFlow()

    fun actualizarFormulario(cambio: (CrearCuentaFormulario) -> CrearCuentaFormulario) {
        estadoMutable.update { it.copy(formulario = cambio(it.formulario), mensajeError = "") }
    }

    fun registrar() {
        if (estado.value.registrando) return
        val formulario = estado.value.formulario
        val correo = validarFormulario(formulario) ?: return
        estadoMutable.update { it.copy(registrando = true, mensajeError = "") }

        viewModelScope.launch {
            try {
                repository.registrarCuenta(correo, formulario.contrasena)
                // No se conserva la contraseña una vez creada la cuenta
                estadoMutable.update {
                    it.copy(correoEnviado = correo, formulario = CrearCuentaFormulario())
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mostrarError(
                    when (e) {
                        is FirebaseAuthUserCollisionException ->
                            "Ya existe una cuenta con este correo. Inicia sesión con ella."
                        is FirebaseAuthWeakPasswordException ->
                            "La contraseña es muy débil. Usa al menos $MINIMO_CONTRASENA caracteres."
                        is FirebaseAuthInvalidCredentialsException ->
                            "El formato del correo no es válido (ej. nombre@correo.com)."
                        is FirebaseNetworkException -> "No hay conexión. Revisa tu internet y vuelve a intentarlo."
                        is FirebaseTooManyRequestsException -> "Hubo demasiados intentos. Espera un momento y vuelve a intentarlo."
                        is ErrorOperacion -> e.message ?: "No se pudo crear la cuenta."
                        else -> "No se pudo crear la cuenta. Vuelve a intentarlo."
                    }
                )
            } finally {
                estadoMutable.update { it.copy(registrando = false) }
            }
        }
    }

    // Volver al formulario vacío, por ejemplo al regresar al login
    fun reiniciar() {
        estadoMutable.value = CrearCuentaEstado()
    }

    private fun mostrarError(mensaje: String) {
        estadoMutable.update { it.copy(mensajeError = mensaje) }
    }

    private fun validarFormulario(formulario: CrearCuentaFormulario): String? = with(formulario) {
        val correoLimpio = correo.trim()

        if (correoLimpio.isBlank() || contrasena.isBlank() || confirmacion.isBlank()) {
            mostrarError("Completa todos los campos.")
        } else if (!Patterns.EMAIL_ADDRESS.matcher(correoLimpio).matches()) {
            mostrarError("El formato del correo no es válido (ej. nombre@correo.com).")
        } else if (contrasena.length < MINIMO_CONTRASENA) {
            mostrarError("La contraseña debe tener al menos $MINIMO_CONTRASENA caracteres.")
        } else if (contrasena != confirmacion) {
            mostrarError("Las contraseñas no coinciden.")
        } else {
            return@with correoLimpio
        }
        null
    }
}
