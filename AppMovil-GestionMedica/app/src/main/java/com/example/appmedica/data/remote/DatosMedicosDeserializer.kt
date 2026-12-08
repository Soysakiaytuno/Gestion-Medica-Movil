package com.example.appmedica.data.remote

import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonParseException
import java.lang.reflect.Type

internal class DatosMedicosDeserializer : JsonDeserializer<DatosMedicosDto> {
    override fun deserialize(json: JsonElement, type: Type, context: JsonDeserializationContext): DatosMedicosDto {
        if (!json.isJsonObject) throw JsonParseException("Respuesta médica inválida")
        val objeto = json.asJsonObject
        val pacientes = context.deserialize<Array<PacienteDto>>(objeto.get("pacientes"), Array<PacienteDto>::class.java)
            ?: throw JsonParseException("Falta la lista de pacientes")
        val citas = context.deserialize<Array<CitaDto>>(objeto.get("citas"), Array<CitaDto>::class.java)
            ?: throw JsonParseException("Falta la lista de citas")
        val diagnosticos = if (objeto.has("diagnosticos")) {
            context.deserialize<Array<DiagnosticoDto>>(objeto.get("diagnosticos"), Array<DiagnosticoDto>::class.java)
                ?.toList() ?: throw JsonParseException("Lista de diagnósticos inválida")
        } else {
            val historiales = context.deserialize<Array<HistorialRemoto>>(objeto.get("pacientes"), Array<HistorialRemoto>::class.java)
            historiales.flatMap { historial ->
                val lista = historial.diagnosticos ?: throw JsonParseException("Falta el historial del paciente")
                lista.map { d ->
                    DiagnosticoDto(d.id, historial.id, d.fecha, d.titulo, d.descripcion,
                        d.version.coerceAtLeast(1), "")
                }
            }
        }
        // Un servidor sin la migración de recetas no manda estas tres colecciones.
        // Aquí se deja en null para que la sincronización lo explique; rechazarlo
        // acá rompería la compatibilidad que cubren las pruebas de contrato.
        val tipos = context.deserialize<Array<TipoMedicamentoDto>>(
            objeto.get("tipos_medicamento"), Array<TipoMedicamentoDto>::class.java)?.toList()
        val medicamentos = context.deserialize<Array<CatalogoMedicamentoDto>>(
            objeto.get("medicamentos"), Array<CatalogoMedicamentoDto>::class.java)?.toList()
        val recetas = context.deserialize<Array<RecetaDto>>(
            objeto.get("recetas"), Array<RecetaDto>::class.java)?.toList()
        return DatosMedicosDto(pacientes.toList(), citas.toList(), diagnosticos,
            objeto.get("servidor_ahora")?.takeUnless { it.isJsonNull }?.asString,
            tipos, medicamentos, recetas)
    }

    private data class HistorialRemoto(val id: String, val diagnosticos: List<DiagnosticoAnidado>?)
    private data class DiagnosticoAnidado(val id: String, val fecha: String, val titulo: String,
        val descripcion: String, val version: Int)
}
