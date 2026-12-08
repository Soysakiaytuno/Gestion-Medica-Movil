package com.example.appmedica.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appmedica.model.EstadoReceta
import com.example.appmedica.repository.ErrorOperacion
import com.example.appmedica.repository.RecetaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Acciones sobre recetas ya guardadas: suspender, reactivar y eliminar. */
class RecetasPacienteViewModel(private val recetas: RecetaRepository) : ViewModel() {
    private val mutableError = MutableStateFlow("")
    val error = mutableError.asStateFlow()
    private val mutableOcupado = MutableStateFlow(false)
    val ocupado = mutableOcupado.asStateFlow()

    fun cambiarEstado(id: String, estado: EstadoReceta) = ejecutar { recetas.cambiarEstado(id, estado) }

    fun eliminar(id: String) = ejecutar { recetas.eliminar(id) }

    fun limpiarError() { mutableError.value = "" }

    private fun ejecutar(accion: suspend () -> Unit) {
        if (mutableOcupado.value) return
        viewModelScope.launch {
            mutableOcupado.value = true
            mutableError.value = ""
            try {
                accion()
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) {
                mutableError.value = (e as? ErrorOperacion)?.message
                    ?: "No se pudo completar la acción. Inténtalo más tarde."
            } finally {
                mutableOcupado.value = false
            }
        }
    }
}
