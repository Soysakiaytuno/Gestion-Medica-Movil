package com.example.appmedica.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.appmedica.MainActivity
import com.example.appmedica.R

object Notificaciones {
    // Cambia este color por el de tu app (formato 0xFFRRGGBB)
    private val COLOR_MARCA = 0xFF00796B.toInt()
    private const val CANAL_RECORDATORIOS = "citas_recordatorio_channel"

    fun mostrarRecordatorio(
        context: Context, tipo: String, citaId: String,
        motivo: String, fecha: String, hora: String
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        crearCanal(manager)

        val horaCorta = hora.take(5)
        val titulo = if (tipo == Recordatorio.TIPO_DIA) "Hoy tienes cita médica" else "Tu cita es en 3 horas"
        val codigo = "$citaId|$tipo".hashCode()

        val abrirApp = PendingIntent.getActivity(
            context,
            codigo,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Lo que se ve con el teléfono bloqueado (sin datos médicos)
        val versionPublica = NotificationCompat.Builder(context, CANAL_RECORDATORIOS)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setColor(COLOR_MARCA)
            .setContentTitle("Recordatorio de cita médica")
            .setContentText("Tienes una cita próxima")
            .build()

        val notificacion = NotificationCompat.Builder(context, CANAL_RECORDATORIOS)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setColor(COLOR_MARCA)
            .setContentTitle(titulo)
            .setContentText("A las $horaCorta: $motivo")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Motivo: $motivo\nHora: $horaCorta")
            )
            .setSubText("Gestión Médica")
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(versionPublica)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(abrirApp)
            .setAutoCancel(true)
            .build()

        manager.notify(codigo, notificacion)
        EstadoNotificaciones.marcarMostrado(context, Recordatorio.clave(citaId, fecha, hora, tipo))
    }

    private fun crearCanal(manager: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CANAL_RECORDATORIOS,
                "Recordatorios de Citas Médicas",
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Recordatorios de tus citas médicas aceptadas" }
            manager.createNotificationChannel(canal)
        }
    }
}