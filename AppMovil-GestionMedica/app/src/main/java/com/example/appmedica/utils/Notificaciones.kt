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
    private const val CANAL_AVISOS = "citas_avisos_channel"

    fun mostrarRecordatorio(
        context: Context, tipo: String, citaId: String,
        motivo: String, fecha: String, hora: String
    ) {
        val horaCorta = hora.take(5)
        val titulo = if (tipo == Recordatorio.TIPO_DIA) "Hoy tienes cita médica" else "Tu cita es en 3 horas"
        publicar(
            context, CANAL_RECORDATORIOS, "$citaId|$tipo".hashCode(),
            titulo = titulo,
            texto = "A las $horaCorta: $motivo",
            detalle = "Motivo: $motivo\nHora: $horaCorta",
            tituloPublico = "Recordatorio de cita médica",
            textoPublico = "Tienes una cita próxima"
        )
        EstadoNotificaciones.marcarMostrado(context, Recordatorio.clave(citaId, fecha, hora, tipo))
    }

    /** Para el paciente: el médico le creó una cita y debe aceptarla o rechazarla. */
    fun mostrarNuevaCita(context: Context, citaId: String, motivo: String, fecha: String, hora: String) {
        publicar(
            context, CANAL_AVISOS, "$citaId|nueva".hashCode(),
            titulo = "Nueva cita médica",
            texto = "Tienes una cita pendiente: acéptala o recházala",
            detalle = "Motivo: $motivo\nFecha: $fecha a las ${hora.take(5)}\n" +
                    "Abre la app para aceptarla o rechazarla.",
            tituloPublico = "Nueva cita médica",
            textoPublico = "Tienes una cita pendiente"
        )
    }

    /** Para el médico: el paciente aceptó o rechazó la cita. */
    fun mostrarRespuesta(
        context: Context, citaId: String, paciente: String, aceptada: Boolean,
        motivo: String, fecha: String, hora: String
    ) {
        val accion = if (aceptada) "aceptó" else "rechazó"
        publicar(
            context, CANAL_AVISOS, "$citaId|resp".hashCode(),
            titulo = if (aceptada) "Cita aceptada" else "Cita rechazada",
            texto = "$paciente $accion la cita del $fecha a las ${hora.take(5)}",
            detalle = "$paciente $accion la cita.\nFecha: $fecha a las ${hora.take(5)}\nMotivo: $motivo",
            tituloPublico = "Respuesta a una cita",
            textoPublico = "Un paciente respondió una cita"
        )
    }

    private fun publicar(
        context: Context, canal: String, codigo: Int,
        titulo: String, texto: String, detalle: String,
        tituloPublico: String, textoPublico: String
    ) {
        if (EstadoNotificaciones.leerPerfil(context) == null) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        crearCanales(manager)

        val abrirApp = PendingIntent.getActivity(
            context,
            codigo,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Lo que se ve con el teléfono bloqueado (sin datos médicos)
        val versionPublica = NotificationCompat.Builder(context, canal)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setColor(COLOR_MARCA)
            .setContentTitle(tituloPublico)
            .setContentText(textoPublico)
            .build()

        val notificacion = NotificationCompat.Builder(context, canal)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setColor(COLOR_MARCA)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(detalle))
            .setSubText("Gestión Médica")
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(versionPublica)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(abrirApp)
            .setAutoCancel(true)
            .build()

        manager.notify(codigo, notificacion)
    }

    private fun crearCanales(manager: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CANAL_RECORDATORIOS, "Recordatorios de Citas Médicas",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Recordatorios de tus citas médicas aceptadas" }
            )
            manager.createNotificationChannel(
                NotificationChannel(
                    CANAL_AVISOS, "Avisos de citas",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Citas nuevas y respuestas de los pacientes" }
            )
        }
    }
}