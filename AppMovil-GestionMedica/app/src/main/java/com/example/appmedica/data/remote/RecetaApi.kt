package com.example.appmedica.data.remote

import com.example.appmedica.data.local.HoraEntity
import com.example.appmedica.data.local.ItemRecetaEntity
import com.example.appmedica.data.local.MedicamentoEntity
import com.example.appmedica.data.local.RecetaEntity
import com.example.appmedica.data.local.TipoMedicamentoEntity
import com.example.appmedica.model.EstadoReceta
import com.google.gson.annotations.SerializedName

// El nombre lleva "Catalogo" porque MedicamentoDto ya existe para openFDA.
data class TipoMedicamentoDto(
    val id: String,
    val nombre: String,
    @SerializedName("unidad_concentracion") val unidadConcentracion: String?,
    @SerializedName("unidad_cantidad") val unidadCantidad: String
) {
    fun toEntity() = TipoMedicamentoEntity(id, nombre, unidadConcentracion, unidadCantidad)
}

data class CatalogoMedicamentoDto(
    val id: String,
    @SerializedName("tipo_id") val tipoId: String,
    val nombre: String
) {
    fun toEntity() = MedicamentoEntity(id, tipoId, nombre)
}

data class HoraDto(val id: String, val hora: String) {
    fun toEntity(itemRecetaId: String) = HoraEntity(id, itemRecetaId, hora)
}

data class ItemRecetaDto(
    val id: String,
    @SerializedName("receta_id") val recetaId: String,
    @SerializedName("medicamento_id") val medicamentoId: String,
    val concentracion: Double?,
    val cantidad: Double,
    val frecuencia: String,
    @SerializedName("fecha_inicio") val fechaInicio: String,
    @SerializedName("fecha_fin") val fechaFin: String,
    val notas: String?,
    val horas: List<HoraDto>?
) {
    fun toEntity() = ItemRecetaEntity(id, recetaId, medicamentoId, concentracion, cantidad,
        frecuencia, fechaInicio, fechaFin, notas.orEmpty())
}

data class RecetaDto(
    val id: String,
    @SerializedName("paciente_id") val pacienteId: String,
    @SerializedName("medico_uid") val medicoUid: String,
    val fecha: String,
    val notas: String?,
    val estado: EstadoReceta,
    @SerializedName("creado_en") val creadoEn: String?,
    val items: List<ItemRecetaDto>?
) {
    fun toEntity() = RecetaEntity(id, pacienteId, medicoUid, fecha, notas.orEmpty(),
        estado, creadoEn.orEmpty())
}

// Peticiones. Los nombres de campo van tal cual porque Gson los serializa así y
// la Edge Function espera p_receta / p_medicamento.
data class MedicamentoNuevoPeticion(val tipo_id: String, val nombre: String)
data class GuardarMedicamentoPeticion(val p_medicamento: MedicamentoNuevoPeticion)

data class ItemRecetaPeticion(
    val medicamento_id: String,
    val concentracion: Double?,
    val cantidad: Double,
    val fecha_inicio: String,
    val fecha_fin: String,
    val notas: String?,
    val horas: List<String>
)

data class RecetaPeticion(
    val id: String?,
    val paciente_id: String,
    val fecha: String,
    val notas: String?,
    val items: List<ItemRecetaPeticion>
)

data class GuardarRecetaPeticion(val p_receta: RecetaPeticion)
data class CambiarEstadoRecetaPeticion(val p_id: String, val p_estado: EstadoReceta)
