package com.example.appmedica

import com.example.appmedica.repository.RelojCitas
import java.time.Instant
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class RelojCitasTest {
    @Test fun horaConfirmadaAvanzaConRelojMonotonicoEnBolivia() {
        var nanos = 0L
        val reloj = RelojCitas({ nanos }, { Instant.parse("2099-01-01T00:00:00Z") })
        reloj.confirmar("2030-01-02T14:00:00Z")
        assertEquals(LocalDateTime.parse("2030-01-02T10:00:00"), reloj.ahora())
        nanos = 60_000_000_000L
        reloj.confirmar(null)
        assertEquals(LocalDateTime.parse("2030-01-02T10:01:00"), reloj.ahora())
    }
}
