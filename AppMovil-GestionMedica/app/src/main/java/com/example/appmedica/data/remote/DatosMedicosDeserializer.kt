package com.example.appmedica.data.remote

import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonParseException
import java.lang.reflect.Type

/** Compatibilidad HTTP con el servidor existente y con la respuesta separada.
 * La persistencia siempre recibe listas independientes, nunca JSON ni diagnósticos en pacientes.
 */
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
        return DatosMedicosDto(pacientes.toList(), citas.toList(), diagnosticos)
    }

    // Representación del contrato HTTP anterior, aislada de las entidades y del dominio.
    private data class HistorialRemoto(val id: String, val diagnosticos: List<DiagnosticoAnidado>?)
    private data class DiagnosticoAnidado(val id: String, val fecha: String, val titulo: String,
        val descripcion: String, val version: Int)
}
