package com.example.appmedica.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appmedica.model.ItemReceta
import com.example.appmedica.model.Medicamento
import com.example.appmedica.model.Paciente
import com.example.appmedica.model.Receta
import com.example.appmedica.model.sinDecimalesInutiles
import com.example.appmedica.model.TipoMedicamento
import com.example.appmedica.repository.ErrorOperacion
import com.example.appmedica.repository.PacienteRepository
import com.example.appmedica.repository.RecetaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class PasoReceta { PACIENTE, MEDICAMENTO, HORARIO, RESUMEN }

data class ErroresReceta(
    val paciente: String? = null,
    val medicamento: String? = null,
    val concentracion: String? = null,
    val cantidad: String? = null,
    val horas: String? = null,
    val fechaInicio: String? = null,
    val fechaFin: String? = null
)

/** Un medicamento mientras se arma. Los números viven como texto hasta validarse. */
data class BorradorMedicamento(
    val medicamentoId: String = "",
    val concentracion: String = "",
    val cantidad: String = "",
    val notas: String = "",
    val horas: List<String> = listOf("08:00"),
    val fechaInicio: String = LocalDate.now().toString(),
    val fechaFin: String = LocalDate.now().plusDays(6).toString(),
    val posicionEditada: Int? = null
)

data class RecetarEstado(
    val paso: PasoReceta = PasoReceta.PACIENTE,
    /** Pasos recorridos, para que volver deshaga el camino real y no uno deducido. */
    val historial: List<PasoReceta> = emptyList(),
    val recetaId: String = "",
    val pacienteId: String = "",
    val busquedaPaciente: String = "",
    val busquedaMedicamento: String = "",
    val borrador: BorradorMedicamento = BorradorMedicamento(),
    val agregados: List<ItemReceta> = emptyList(),
    val notasGenerales: String = "",
    val errores: ErroresReceta = ErroresReceta(),
    val guardando: Boolean = false,
    val mensajeError: String = "",
    val guardada: Boolean = false
) {
    val editando: Boolean get() = recetaId.isNotBlank()
}

private val FORMATO_HORA = Regex("^([01][0-9]|2[0-3]):[0-5][0-9]$")

class RecetarViewModel(
    private val recetas: RecetaRepository,
    pacientesRepository: PacienteRepository
) : ViewModel() {

    private val mutable = MutableStateFlow(RecetarEstado())
    val estado = mutable.asStateFlow()

    val tipos: StateFlow<List<TipoMedicamento>> = recetas.observarTipos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val medicamentos: StateFlow<List<Medicamento>> = recetas.observarMedicamentos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Los pacientes se filtran igual que en la pantalla de inicio. */
    val pacientes: StateFlow<List<Paciente>> = pacientesRepository.pacientes
        .combine(mutable) { todos, estado ->
            val busqueda = estado.busquedaPaciente.trim()
            if (busqueda.isEmpty()) todos else todos.filter {
                "${it.nombre} ${it.apellidoPaterno} ${it.apellidoMaterno}".contains(busqueda, true) ||
                    it.ci.contains(busqueda)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun tipoDe(medicamentoId: String): TipoMedicamento? {
        val medicamento = medicamentos.value.firstOrNull { it.id == medicamentoId } ?: return null
        return tipos.value.firstOrNull { it.id == medicamento.tipoId }
    }

    fun nombreDe(medicamentoId: String) =
        medicamentos.value.firstOrNull { it.id == medicamentoId }?.nombre.orEmpty()

    // ---- paso 1: paciente ----

    fun empezar(pacienteId: String = "") {
        // Al entrar desde el historial el paciente ya está elegido y se salta el
        // paso 1, pero queda en el historial para poder volver a cambiarlo.
        mutable.value = if (pacienteId.isBlank()) RecetarEstado()
        else RecetarEstado(
            pacienteId = pacienteId,
            paso = PasoReceta.MEDICAMENTO,
            historial = listOf(PasoReceta.PACIENTE)
        )
    }

    /** Vuelve a cargar una receta existente para editarla. */
    fun editar(receta: Receta) {
        mutable.value = RecetarEstado(
            paso = PasoReceta.RESUMEN,
            recetaId = receta.id,
            pacienteId = receta.pacienteId,
            notasGenerales = receta.notas,
            agregados = receta.items
        )
    }

    /** Trae la receta de la caché local y abre el flujo en el resumen. */
    fun cargarParaEditar(id: String) {
        if (mutable.value.recetaId == id) return
        viewModelScope.launch {
            val receta = recetas.porId(id)
            if (receta == null) {
                mutable.value = mutable.value.copy(
                    mensajeError = "No se encontró la receta. Actualiza la lista e inténtalo de nuevo.")
            } else editar(receta)
        }
    }

    fun buscarPaciente(texto: String) {
        val actual = mutable.value
        mutable.value = actual.copy(
            busquedaPaciente = texto, errores = actual.errores.copy(paciente = null))
    }

    fun elegirPaciente(id: String) {
        mutable.value = mutable.value.copy(pacienteId = id, errores = ErroresReceta())
    }

    // ---- paso 2: medicamento ----

    fun buscarMedicamento(texto: String) {
        val actual = mutable.value
        mutable.value = actual.copy(
            busquedaMedicamento = texto, errores = actual.errores.copy(medicamento = null))
    }

    fun elegirMedicamento(id: String) {
        val actual = mutable.value
        // Volver a elegir el mismo medicamento no borra nada: solo cambiar de
        // medicamento limpia la dosis, porque las unidades ya no coinciden.
        if (id == actual.borrador.medicamentoId) return
        mutable.value = actual.copy(
            busquedaMedicamento = "",
            borrador = actual.borrador.copy(
                medicamentoId = id, concentracion = "", cantidad = "", notas = ""),
            errores = actual.errores.copy(
                medicamento = null, concentracion = null, cantidad = null)
        )
    }

    fun cambiarConcentracion(valor: String) =
        editarBorrador({ it.copy(concentracion = null) }) { it.copy(concentracion = valor) }

    fun cambiarCantidad(valor: String) =
        editarBorrador({ it.copy(cantidad = null) }) { it.copy(cantidad = valor) }

    fun cambiarNotas(valor: String) = editarBorrador { it.copy(notas = valor) }

    fun cambiarFechaInicio(valor: String) =
        editarBorrador({ it.copy(fechaInicio = null) }) { it.copy(fechaInicio = valor) }

    fun cambiarFechaFin(valor: String) =
        editarBorrador({ it.copy(fechaFin = null) }) { it.copy(fechaFin = valor) }

    // ---- paso 3: horarios ----

    fun cambiarHora(indice: Int, valor: String) =
        editarBorrador({ it.copy(horas = null) }) { borrador ->
            borrador.copy(horas = borrador.horas.toMutableList().also { it[indice] = valor })
        }

    fun agregarHora() = editarBorrador({ it.copy(horas = null) }) { it.copy(horas = it.horas + "") }

    /** Nunca se borra la última: un tratamiento sin horario no notifica nada. */
    fun quitarHora(indice: Int) = editarBorrador({ it.copy(horas = null) }) { borrador ->
        if (borrador.horas.size <= 1) borrador
        else borrador.copy(horas = borrador.horas.filterIndexed { i, _ -> i != indice })
    }

    /**
     * Al escribir se borra el error de ese campo: el aviso en rojo dejó de ser
     * cierto en cuanto el médico empezó a corregirlo.
     */
    private fun editarBorrador(
        limpiarError: (ErroresReceta) -> ErroresReceta = { it },
        cambio: (BorradorMedicamento) -> BorradorMedicamento
    ) {
        val actual = mutable.value
        mutable.value = actual.copy(
            borrador = cambio(actual.borrador),
            errores = limpiarError(actual.errores)
        )
    }

    // ---- navegación entre pasos ----

    fun siguiente() {
        val actual = mutable.value
        when (actual.paso) {
            PasoReceta.PACIENTE ->
                if (actual.pacienteId.isBlank()) {
                    marcar(ErroresReceta(paciente = "Elige al paciente para continuar."))
                } else avanzar(PasoReceta.MEDICAMENTO)

            PasoReceta.MEDICAMENTO -> validarMedicamento()?.let(::marcar) ?: avanzar(PasoReceta.HORARIO)

            PasoReceta.HORARIO -> {
                val error = validarHorario()
                if (error != null) marcar(error) else confirmarMedicamento()
            }

            PasoReceta.RESUMEN -> guardar()
        }
    }

    /**
     * Deshace un paso. Con el historial vacío no hay a dónde volver y la
     * pantalla sale del flujo.
     */
    fun atras() {
        val actual = mutable.value
        val destino = actual.historial.lastOrNull() ?: return
        val base = actual.copy(
            paso = destino,
            historial = actual.historial.dropLast(1),
            errores = ErroresReceta(),
            mensajeError = ""
        )
        // Al volver del resumen al horario se retoma el medicamento recién agregado,
        // que si no aparecería en blanco.
        mutable.value = if (destino == PasoReceta.HORARIO && base.borrador.medicamentoId.isBlank()
            && base.agregados.isNotEmpty()) {
            base.copy(
                agregados = base.agregados.dropLast(1),
                borrador = borradorDe(base.agregados.last())
            )
        } else base
    }

    private fun avanzar(paso: PasoReceta) {
        val actual = mutable.value
        mutable.value = actual.copy(paso = paso, historial = actual.historial + actual.paso,
            errores = ErroresReceta(), mensajeError = "")
    }

    private fun borradorDe(item: ItemReceta, posicion: Int? = null) = BorradorMedicamento(
        medicamentoId = item.medicamentoId,
        concentracion = item.concentracion?.sinDecimalesInutiles().orEmpty(),
        cantidad = item.cantidad.sinDecimalesInutiles(),
        notas = item.notas,
        horas = item.horas.ifEmpty { listOf("08:00") },
        fechaInicio = item.fechaInicio,
        fechaFin = item.fechaFin,
        posicionEditada = posicion
    )

    private fun marcar(errores: ErroresReceta) { mutable.value = mutable.value.copy(errores = errores) }

    private fun validarMedicamento(): ErroresReceta? {
        val borrador = mutable.value.borrador
        val tipo = tipoDe(borrador.medicamentoId)
        val cantidad = borrador.cantidad.trim().replace(',', '.').toDoubleOrNull()
        val concentracion = borrador.concentracion.trim().replace(',', '.').toDoubleOrNull()
        val errores = ErroresReceta(
            medicamento = if (borrador.medicamentoId.isBlank()) "Elige un medicamento del catálogo." else null,
            cantidad = when {
                borrador.cantidad.isBlank() -> "Indica cuánto debe tomar."
                cantidad == null || cantidad <= 0 -> "La cantidad debe ser un número mayor que cero."
                else -> null
            },
            concentracion = when {
                tipo?.unidadConcentracion == null -> null
                borrador.concentracion.isBlank() -> "Este tipo necesita concentración."
                concentracion == null || concentracion <= 0 -> "La concentración debe ser un número mayor que cero."
                else -> null
            }
        )
        return errores.takeIf {
            it.medicamento != null || it.cantidad != null || it.concentracion != null
        }
    }

    private fun validarHorario(): ErroresReceta? {
        val borrador = mutable.value.borrador
        val hoy = LocalDate.now().toString()
        val inicio = fechaValida(borrador.fechaInicio)
        val fin = fechaValida(borrador.fechaFin)
        val errores = ErroresReceta(
            horas = when {
                borrador.horas.any { !FORMATO_HORA.matches(it.trim()) } -> "Usa el formato HH:MM, por ejemplo 08:30."
                borrador.horas.map { it.trim() }.distinct().size != borrador.horas.size ->
                    "Hay horarios repetidos."
                else -> null
            },
            fechaInicio = if (inicio == null) "Usa el formato AAAA-MM-DD." else null,
            fechaFin = when {
                fin == null -> "Usa el formato AAAA-MM-DD."
                inicio != null && fin < inicio -> "La fecha de fin no puede ser anterior al inicio."
                fin < hoy -> "El tratamiento terminaría antes de hoy."
                else -> null
            }
        )
        return errores.takeIf {
            it.horas != null || it.fechaInicio != null || it.fechaFin != null
        }
    }

    private fun fechaValida(valor: String): String? =
        runCatching { LocalDate.parse(valor.trim()).toString() }.getOrNull()

    /** Cierra el medicamento en curso y lleva al resumen. */
    private fun confirmarMedicamento() {
        val actual = mutable.value
        val borrador = actual.borrador
        val tipo = tipoDe(borrador.medicamentoId)
        val item = ItemReceta(
            medicamentoId = borrador.medicamentoId,
            concentracion = if (tipo?.unidadConcentracion == null) null
                else borrador.concentracion.trim().replace(',', '.').toDoubleOrNull(),
            cantidad = borrador.cantidad.trim().replace(',', '.').toDoubleOrNull() ?: 0.0,
            fechaInicio = borrador.fechaInicio.trim(),
            fechaFin = borrador.fechaFin.trim(),
            notas = borrador.notas,
            horas = borrador.horas.map { it.trim() }.distinct().sorted()
        )
        val lista = actual.agregados.toMutableList()
        val posicion = borrador.posicionEditada
        if (posicion != null && posicion in lista.indices) lista[posicion] = item else lista += item
        mutable.value = actual.copy(
            paso = PasoReceta.RESUMEN,
            historial = actual.historial + actual.paso,
            agregados = lista,
            borrador = BorradorMedicamento(),
            busquedaMedicamento = "",
            errores = ErroresReceta()
        )
    }

    // ---- paso 4: resumen ----

    fun agregarOtroMedicamento() {
        val actual = mutable.value
        mutable.value = actual.copy(
            paso = PasoReceta.MEDICAMENTO,
            historial = actual.historial + actual.paso,
            borrador = BorradorMedicamento(),
            busquedaMedicamento = "",
            errores = ErroresReceta()
        )
    }

    fun editarAgregado(posicion: Int) {
        val actual = mutable.value
        val item = actual.agregados.getOrNull(posicion) ?: return
        mutable.value = actual.copy(
            paso = PasoReceta.MEDICAMENTO,
            historial = actual.historial + actual.paso,
            borrador = borradorDe(item, posicion),
            busquedaMedicamento = "",
            errores = ErroresReceta()
        )
    }

    fun quitarAgregado(posicion: Int) {
        val lista = mutable.value.agregados.filterIndexed { i, _ -> i != posicion }
        mutable.value = mutable.value.copy(agregados = lista)
    }

    fun cambiarNotasGenerales(valor: String) {
        mutable.value = mutable.value.copy(notasGenerales = valor)
    }

    fun crearMedicamento(nombre: String, tipoId: String) {
        if (nombre.isBlank() || tipoId.isBlank()) return
        viewModelScope.launch {
            mutable.value = mutable.value.copy(guardando = true, mensajeError = "")
            try {
                recetas.crearMedicamento(tipoId, nombre)
                // El catálogo vuelve completo del servidor; se ubica por nombre y tipo.
                val creado = medicamentos.value.firstOrNull {
                    it.nombre.equals(nombre.trim(), true) && it.tipoId == tipoId
                }
                mutable.value = mutable.value.copy(guardando = false)
                creado?.let { elegirMedicamento(it.id) }
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) {
                mutable.value = mutable.value.copy(guardando = false, mensajeError = mensajeDe(e))
            }
        }
    }

    /** Nada se envía hasta aquí: la receta viaja completa en una sola llamada. */
    private fun guardar() {
        val actual = mutable.value
        if (actual.agregados.isEmpty()) {
            mutable.value = actual.copy(mensajeError = "Agrega al menos un medicamento a la receta.")
            return
        }
        if (actual.guardando) return
        viewModelScope.launch {
            mutable.value = actual.copy(guardando = true, mensajeError = "")
            try {
                recetas.guardar(Receta(
                    id = actual.recetaId,
                    pacienteId = actual.pacienteId,
                    fecha = LocalDate.now().toString(),
                    notas = actual.notasGenerales,
                    items = actual.agregados
                ))
                mutable.value = mutable.value.copy(guardando = false, guardada = true)
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) {
                mutable.value = mutable.value.copy(guardando = false, mensajeError = mensajeDe(e))
            }
        }
    }

    private fun mensajeDe(e: Exception) = (e as? ErrorOperacion)?.message
        ?: "No se pudo guardar la receta. Revisa tu conexión e inténtalo de nuevo."
}
