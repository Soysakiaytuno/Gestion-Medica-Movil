package com.example.appmedica

import com.example.appmedica.model.*
import java.time.LocalDateTime
import org.junit.Assert.*
import org.junit.Test

class VigenciaCitasTest {
    private val ahora = LocalDateTime.parse("2030-01-02T10:00")
    private val lista = listOf(
        Cita("pasada", "p", "2030-01-01", "09:00", "Control", EstadoCita.ACEPTADA),
        Cita("exacta", "p", "2030-01-02", "10:00", "Control"),
        Cita("b", "p", "2030-01-02", "11:00", "Control"),
        Cita("a", "p", "2030-01-02", "11:00", "Control"),
        Cita("aceptada", "p", "2030-01-03", "09:00", "Control", EstadoCita.ACEPTADA),
        Cita("rechazada", "p", "2030-01-01", "09:00", "Control", EstadoCita.RECHAZADA),
        Cita("rechazada-futura", "p", "2030-01-04", "09:00", "Control", EstadoCita.RECHAZADA)
    )
    @Test fun cuatroFiltrosTienenOrdenEstableYConservanHistorial() {
        assertEquals(listOf("a", "b", "aceptada", "rechazada-futura"), filtrarAgenda(lista, null, ahora).map { it.id })
        assertEquals(listOf("a", "b"), filtrarAgenda(lista, EstadoCita.PENDIENTE, ahora).map { it.id })
        assertEquals(listOf("aceptada"), filtrarAgenda(lista, EstadoCita.ACEPTADA, ahora).map { it.id })
        assertEquals(listOf("rechazada-futura", "rechazada"), filtrarAgenda(lista, EstadoCita.RECHAZADA, ahora).map { it.id })
        assertEquals(7, lista.size)
        assertEquals(EstadoCita.ACEPTADA, lista.first().estado)
    }
    @Test fun alLlegarLaHoraDesapareceSinCambiarSuEstadoLocal() {
        val cita = lista.first { it.id == "a" }
        assertEquals(1, filtrarAgenda(listOf(cita), null, ahora).size)
        assertTrue(filtrarAgenda(listOf(cita), null, ahora.plusHours(1)).isEmpty())
        assertEquals(EstadoCita.PENDIENTE, cita.estado)
    }
}
