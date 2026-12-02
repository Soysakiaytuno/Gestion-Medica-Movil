package com.example.appmedica.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.appmedica.MainActivity
import com.example.appmedica.R
import java.time.LocalDate
import java.time.temporal.ChronoUnit

// Cambia este color por el de tu app (formato 0xFFRRGGBB)
private val COLOR_MARCA = 0xFF00796B.toInt()

class ReceptorCita : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val citaId = intent.getStringExtra("EXTRA_CITA_ID") ?: return
        val motivo = intent.getStringExtra("EXTRA_MOTIVO") ?: "Consulta médica"
        val horaCita = intent.getStringExtra("EXTRA_HORA_CITA") ?: ""
        val fechaCita = intent.getStringExtra("EXTRA_FECHA_CITA") ?: ""

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "citas_recordatorio_channel"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Recordatorios de Citas Médicas",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificaciones de citas programadas para 5 horas antes"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val abrirApp = PendingIntent.getActivity(
            context,
            citaId.hashCode(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cuando = textoCuando(fechaCita, horaCita)

        // Lo que se ve con el teléfono bloqueado (sin datos médicos)
        val versionPublica = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setColor(COLOR_MARCA)
            .setContentTitle("Recordatorio de cita médica")
            .setContentText("Tienes una cita próxima")
            .build()

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setColor(COLOR_MARCA)
            .setContentTitle("Cita médica $cuando".trim())
            .setContentText(motivo)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Motivo: $motivo\nCuándo: $cuando")
            )
            .setSubText("Gestión Médica")
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(versionPublica)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(abrirApp)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(citaId.hashCode(), notification)
    }

    private fun textoCuando(fecha: String, hora: String): String {
        val dia = runCatching {
            when (ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(fecha))) {
                0L -> "hoy"
                1L -> "mañana"
                else -> "el $fecha"
            }
        }.getOrDefault("")
        val horaTexto = if (hora.isNotBlank()) "a las $hora" else ""
        return listOf(dia, horaTexto).filter { it.isNotBlank() }.joinToString(" ")
    }
}