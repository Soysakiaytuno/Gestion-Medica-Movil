package com.example.appmedica.repository

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** Avanza desde la última hora confirmada sin depender de cambios al reloj del teléfono. */
class RelojCitas(
    private val nanosegundos: () -> Long = System::nanoTime,
    private val instanteLocal: () -> Instant = Instant::now
) {
    private data class Referencia(val instante: Instant, val nanos: Long)
    @Volatile private var referencia: Referencia? = null

    fun confirmar(iso: String?) {
        val instante = iso?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: return
        referencia = Referencia(instante, nanosegundos())
    }

    fun ahora(): LocalDateTime {
        val base = referencia
        val instante = base?.let { it.instante.plusNanos(nanosegundos() - it.nanos) } ?: instanteLocal()
        return LocalDateTime.ofInstant(instante, ZoneId.of("America/La_Paz"))
    }
}
