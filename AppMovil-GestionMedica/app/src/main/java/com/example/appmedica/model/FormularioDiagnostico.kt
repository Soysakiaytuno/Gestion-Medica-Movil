package com.example.appmedica.model

import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

data class FormularioDiagnostico(
    val id: String = UUID.randomUUID().toString(),
    val fecha: String = LocalDate.now(ZoneId.of("America/La_Paz")).toString(),
    val titulo: String = "",
    val descripcion: String = ""
)

data class ErroresDiagnostico(val fecha: String? = null, val titulo: String? = null,
    val descripcion: String? = null) {
    val hayErrores get() = fecha != null || titulo != null || descripcion != null
}

fun validarDiagnostico(formulario: FormularioDiagnostico, nacimiento: LocalDate,
    hoy: LocalDate = LocalDate.now(ZoneId.of("America/La_Paz"))): ErroresDiagnostico {
    val fecha = runCatching { LocalDate.parse(formulario.fecha.trim()) }.getOrNull()
    return ErroresDiagnostico(
        fecha = when {
            fecha == null -> "Ingresa una fecha válida: AAAA-MM-DD."
            fecha.isAfter(hoy) -> "La fecha de atención no puede ser futura."
            fecha.isBefore(nacimiento) -> "La fecha no puede ser anterior al nacimiento."
            else -> null
        },
        titulo = when {
            formulario.titulo.isBlank() -> "El título es obligatorio."
            formulario.titulo.trim().length > 200 -> "El título admite hasta 200 caracteres."
            else -> null
        },
        descripcion = when {
            formulario.descripcion.isBlank() -> "La descripción es obligatoria."
            formulario.descripcion.trim().length > 10000 -> "La descripción admite hasta 10000 caracteres."
            else -> null
        }
    )
}
