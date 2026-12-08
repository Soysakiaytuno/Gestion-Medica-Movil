package com.example.appmedica.model

import java.time.LocalDateTime

fun filtrarAgenda(citas: List<Cita>, estado: EstadoCita?, ahora: LocalDateTime): List<Cita> {
    val visibles = citas.filter { cita ->
        (estado == null || cita.estado == estado) &&
            (estado == EstadoCita.RECHAZADA || LocalDateTime.parse("${cita.fecha}T${cita.hora}") > ahora)
    }
    val orden = compareBy<Cita>({ it.fecha }, { it.hora }, { it.id })
    return visibles.sortedWith(if (estado == EstadoCita.RECHAZADA) orden.reversed() else orden)
}
