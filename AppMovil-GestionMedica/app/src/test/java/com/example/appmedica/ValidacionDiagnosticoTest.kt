package com.example.appmedica

import com.example.appmedica.model.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ValidacionDiagnosticoTest {
    private val nacimiento = LocalDate.of(2000, 1, 1)
    private val hoy = LocalDate.of(2026, 12, 7)
    private val valido = FormularioDiagnostico(fecha = "2026-12-07", titulo = "Control", descripcion = "Consulta")

    @Test fun aceptaAtencionesPasadasYActuales() {
        assertFalse(validarDiagnostico(valido, nacimiento, hoy).hayErrores)
        assertFalse(validarDiagnostico(valido.copy(fecha = " 2000-02-29 "), nacimiento, hoy).hayErrores)
    }
    @Test fun muestraTodosLosErroresEnUnIntento() {
        val errores = validarDiagnostico(valido.copy(fecha = "2026-02-30", titulo = " ", descripcion = ""), nacimiento, hoy)
        assertNotNull(errores.fecha)
        assertNotNull(errores.titulo)
        assertNotNull(errores.descripcion)
    }
    @Test fun rechazaFechasFuturasAnterioresAlNacimientoYFormatosIncorrectos() {
        listOf("2026-12-08", "1999-12-31", "07/12/2026", "2026-2-01", "").forEach {
            assertNotNull(it, validarDiagnostico(valido.copy(fecha = it), nacimiento, hoy).fecha)
        }
    }
    @Test fun validaLimitesDelTexto() {
        assertFalse(validarDiagnostico(valido.copy(titulo = "a".repeat(200), descripcion = "a".repeat(10000)), nacimiento, hoy).hayErrores)
        val errores = validarDiagnostico(valido.copy(titulo = "a".repeat(201), descripcion = "a".repeat(10001)), nacimiento, hoy)
        assertNotNull(errores.titulo)
        assertNotNull(errores.descripcion)
    }
}
