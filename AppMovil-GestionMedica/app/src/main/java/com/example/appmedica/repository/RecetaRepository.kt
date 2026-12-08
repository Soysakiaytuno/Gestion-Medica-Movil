package com.example.appmedica.repository

import com.example.appmedica.data.local.RecetaCompleta
import com.example.appmedica.data.remote.CambiarEstadoRecetaPeticion
import com.example.appmedica.data.remote.EliminarPeticion
import com.example.appmedica.data.remote.GuardarMedicamentoPeticion
import com.example.appmedica.data.remote.GuardarRecetaPeticion
import com.example.appmedica.data.remote.ItemRecetaPeticion
import com.example.appmedica.data.remote.MedicamentoNuevoPeticion
import com.example.appmedica.data.remote.RecetaPeticion
import com.example.appmedica.model.EstadoReceta
import com.example.appmedica.model.ItemReceta
import com.example.appmedica.model.Medicamento
import com.example.appmedica.model.Receta
import com.example.appmedica.model.TipoMedicamento
import kotlinx.coroutines.flow.map

class RecetaRepository(private val almacen: AlmacenMedico) {

    fun observarTipos() = almacen.database.catalogoDao().observarTipos()
        .map { lista -> lista.map { TipoMedicamento(it.id, it.nombre, it.unidadConcentracion, it.unidadCantidad) } }

    fun observarMedicamentos() = almacen.database.catalogoDao().observarMedicamentos()
        .map { lista -> lista.map { Medicamento(it.id, it.tipoId, it.nombre) } }

    fun observarPorPaciente(pacienteId: String) = almacen.database.recetaDao()
        .observarPorPaciente(pacienteId).map { lista -> lista.map { it.toDominio() } }

    fun observarTodas() = almacen.database.recetaDao()
        .observarTodas().map { lista -> lista.map { it.toDominio() } }

    suspend fun porId(id: String) = almacen.database.recetaDao().porId(id)?.toDominio()

    /**
     * El servidor devuelve el catálogo completo, así que el medicamento nuevo
     * llega por el Flow de Room; quien lo necesite lo ubica por nombre y tipo.
     */
    suspend fun crearMedicamento(tipoId: String, nombre: String) {
        val peticion = GuardarMedicamentoPeticion(MedicamentoNuevoPeticion(tipoId, nombre.trim()))
        almacen.ejecutar { guardarMedicamento(it, peticion) }
    }

    /** id vacío crea; id con valor edita reemplazando todos los medicamentos. */
    suspend fun guardar(receta: Receta) {
        val peticion = GuardarRecetaPeticion(RecetaPeticion(
            id = receta.id.ifBlank { null },
            paciente_id = receta.pacienteId,
            fecha = receta.fecha,
            notas = receta.notas.trim().ifBlank { null },
            items = receta.items.map { item ->
                ItemRecetaPeticion(
                    medicamento_id = item.medicamentoId,
                    concentracion = item.concentracion,
                    cantidad = item.cantidad,
                    fecha_inicio = item.fechaInicio,
                    fecha_fin = item.fechaFin,
                    notas = item.notas.trim().ifBlank { null },
                    horas = item.horas.distinct().sorted()
                )
            }
        ))
        almacen.ejecutar { guardarReceta(it, peticion) }
    }

    suspend fun cambiarEstado(id: String, estado: EstadoReceta) {
        val peticion = CambiarEstadoRecetaPeticion(id, estado)
        almacen.ejecutar { cambiarEstadoReceta(it, peticion) }
    }

    suspend fun eliminar(id: String) {
        val peticion = EliminarPeticion(id)
        almacen.ejecutar { eliminarReceta(it, peticion) }
    }
}

internal fun RecetaCompleta.toDominio() = Receta(
    id = receta.id,
    pacienteId = receta.pacienteId,
    medicoUid = receta.medicoUid,
    fecha = receta.fecha,
    notas = receta.notas,
    estado = receta.estado,
    items = items.map { conHoras ->
        ItemReceta(
            id = conHoras.item.id,
            medicamentoId = conHoras.item.medicamentoId,
            concentracion = conHoras.item.concentracion,
            cantidad = conHoras.item.cantidad,
            fechaInicio = conHoras.item.fechaInicio,
            fechaFin = conHoras.item.fechaFin,
            notas = conHoras.item.notas,
            horas = conHoras.horas.map { it.hora }.sorted()
        )
    }
)
