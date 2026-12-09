package com.example.appmedica.utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.appmedica.model.Cita
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

object Recordatorio {

    const val TIPO_DIA = "DIA"
    const val TIPO_3H = "3H"
    private const val TRES_HORAS_MS = 3 * 60 * 60 * 1000L

    fun clave(citaId: String, fecha: String, hora: String, tipo: String): String =
        if (tipo == TIPO_DIA) "$citaId|$fecha|$tipo" else "$citaId|$fecha|$hora|$tipo"

    /**
     * Aviso del día: a las 00:01 del día de la cita; si ya pasó ese momento y la cita sigue
     * en el futuro, se muestra de inmediato (una sola vez).
     * Aviso de 3 h: solo si aún falta tiempo para esa hora.
     * Si la cita ya pasó, no se avisa nada.
     */
    fun programarRecordatorios(context: Context, cita: Cita) {
        if (EstadoNotificaciones.leerPerfil(context) == null) return
        try {
            val zona = ZoneId.systemDefault()
            val fecha = LocalDate.parse(cita.fecha)
            val inicio = fecha.atTime(LocalTime.parse(cita.hora)).atZone(zona).toInstant().toEpochMilli()
            val ahora = System.currentTimeMillis()

            if (inicio <= ahora) {
                cancelarRecordatorios(context, cita.id)
                return
            }
            EstadoNotificaciones.agregarProgramada(context, cita.id)

            val inicioDia = fecha.atTime(0, 1).atZone(zona).toInstant().toEpochMilli()
            if (inicioDia > ahora) {
                programar(context, cita, TIPO_DIA, inicioDia)
            } else {
                cancelar(context, codigo(cita.id, TIPO_DIA))
                if (!EstadoNotificaciones.yaMostrado(context, clave(cita.id, cita.fecha, cita.hora, TIPO_DIA))) {
                    Notificaciones.mostrarRecordatorio(
                        context, TIPO_DIA, cita.id, cita.motivo, cita.fecha, cita.hora
                    )
                }
            }

            val tresHoras = inicio - TRES_HORAS_MS
            if (tresHoras > ahora) {
                programar(context, cita, TIPO_3H, tresHoras)
            } else {
                cancelar(context, codigo(cita.id, TIPO_3H))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun cancelarRecordatorios(context: Context, citaId: String) {
        cancelar(context, codigo(citaId, TIPO_DIA))
        cancelar(context, codigo(citaId, TIPO_3H))
        cancelar(context, citaId.hashCode()) // alarma antigua de 5 h
        EstadoNotificaciones.quitarProgramada(context, citaId)
    }

    fun cancelarTodos(context: Context) {
        EstadoNotificaciones.programadas(context).forEach { cancelarRecordatorios(context, it) }
    }

    private fun codigo(citaId: String, tipo: String) = "$citaId|$tipo".hashCode()

    private fun programar(context: Context, cita: Cita, tipo: String, momento: Long) {
        val controlador = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intento = Intent(context, ReceptorCita::class.java).apply {
            putExtra("EXTRA_CITA_ID", cita.id)
            putExtra("EXTRA_TIPO", tipo)
            putExtra("EXTRA_MOTIVO", cita.motivo)
            putExtra("EXTRA_HORA_CITA", cita.hora)
            putExtra("EXTRA_FECHA_CITA", cita.fecha)
        }
        val pendiente = PendingIntent.getBroadcast(
            context,
            codigo(cita.id, tipo),
            intento,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !controlador.canScheduleExactAlarms()) {
            controlador.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, momento, pendiente)
        } else {
            controlador.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, momento, pendiente)
        }
    }

    private fun cancelar(context: Context, codigo: Int) {
        val controlador = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendiente = PendingIntent.getBroadcast(
            context,
            codigo,
            Intent(context, ReceptorCita::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        controlador.cancel(pendiente)
        pendiente.cancel()
    }
}