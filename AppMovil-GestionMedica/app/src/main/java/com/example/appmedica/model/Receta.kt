package com.example.appmedica.model

/** Presentación del medicamento. unidadConcentracion nula = el tipo no la lleva. */
data class TipoMedicamento(
    val id: String,
    val nombre: String,
    val unidadConcentracion: String?,
    val unidadCantidad: String
)

data class Medicamento(val id: String, val tipoId: String, val nombre: String)

enum class EstadoReceta { ACTIVA, SUSPENDIDA }

/**
 * Lo que ve el médico. FINALIZADA no se guarda en la base: se deduce de las
 * fechas de fin, para no depender de un proceso que corra todos los días.
 */
enum class EtiquetaReceta { ACTIVA, SUSPENDIDA, FINALIZADA }

data class ItemReceta(
    val id: String = "",
    val medicamentoId: String,
    val concentracion: Double?,
    val cantidad: Double,
    val fechaInicio: String,
    val fechaFin: String,
    val notas: String = "",
    val horas: List<String> = emptyList()
)

data class Receta(
    val id: String = "",
    val pacienteId: String,
    val medicoUid: String = "",
    val fecha: String,
    val notas: String = "",
    val estado: EstadoReceta = EstadoReceta.ACTIVA,
    val items: List<ItemReceta> = emptyList()
)

/** Las fechas son ISO (aaaa-mm-dd), así que comparar como texto ya las ordena. */
fun Receta.etiqueta(hoy: String): EtiquetaReceta = when {
    estado == EstadoReceta.SUSPENDIDA -> EtiquetaReceta.SUSPENDIDA
    items.none { it.fechaFin >= hoy } -> EtiquetaReceta.FINALIZADA
    else -> EtiquetaReceta.ACTIVA
}

/** Espejo de las reglas del servidor, para poder deshabilitar botones en la UI. */
fun Receta.sePuedeEditar(hoy: String) = etiqueta(hoy) == EtiquetaReceta.ACTIVA

/** Reactivar una receta vencida no encendería ningún recordatorio. */
fun Receta.sePuedeReactivar(hoy: String) =
    estado == EstadoReceta.SUSPENDIDA && items.any { it.fechaFin >= hoy }

fun Receta.sePuedeEliminar(hoy: String) = items.isNotEmpty() && items.all { it.fechaInicio > hoy }

/** "1 tableta de 500 mg". Un solo lugar para que notificación y pantallas coincidan. */
fun ItemReceta.dosis(tipo: TipoMedicamento?): String = buildString {
    append(cantidad.sinDecimalesInutiles())
    tipo?.unidadCantidad?.let { append(" ").append(it) }
    concentracion?.let { valor ->
        append(" de ").append(valor.sinDecimalesInutiles())
        tipo?.unidadConcentracion?.let { unidad -> append(" ").append(unidad) }
    }
}

/**
 * Medicamentos que aparecen más de una vez con la misma dosis y las mismas
 * fechas: casi seguro son un descuido y deberían ser una sola entrada con
 * varios horarios. Dos entradas con dosis distintas sí son legítimas.
 */
fun List<ItemReceta>.medicamentosDuplicados(): Set<String> =
    groupBy { listOf(it.medicamentoId, it.concentracion, it.cantidad, it.fechaInicio, it.fechaFin) }
        .values.filter { it.size > 1 }
        .map { it.first().medicamentoId }
        .toSet()

/** Las tomas de hoy, ordenadas por hora. Solo tratamientos activos y vigentes. */
fun tomasDelDia(
    recetas: List<Receta>,
    medicamentos: List<Medicamento>,
    tipos: List<TipoMedicamento>,
    hoy: String
): List<TomaDelDia> = recetas
    .filter { it.estado == EstadoReceta.ACTIVA }
    .flatMap { it.items }
    .filter { it.fechaInicio <= hoy && hoy <= it.fechaFin }
    .flatMap { item ->
        val medicamento = medicamentos.firstOrNull { it.id == item.medicamentoId }
        val tipo = tipos.firstOrNull { it.id == medicamento?.tipoId }
        item.horas.map { hora ->
            TomaDelDia(hora, item.id, medicamento?.nombre ?: "Medicamento", item.dosis(tipo))
        }
    }
    .sortedBy { it.hora }

data class TomaDelDia(
    val hora: String,
    val itemRecetaId: String,
    val medicamento: String,
    val dosis: String
)

/** "500" en vez de "500.0"; "2.5" se conserva. */
fun Double.sinDecimalesInutiles(): String =
    if (this == kotlin.math.floor(this) && !this.isInfinite()) this.toLong().toString()
    else this.toString().trimEnd('0').trimEnd('.')
