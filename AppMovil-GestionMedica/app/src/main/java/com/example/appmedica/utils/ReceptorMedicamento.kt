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
import java.time.LocalDateTime

class ReceptorMedicamento : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (EstadoNotificaciones.leerPerfil(context) == null) return
        val id = intent.getStringExtra(RecordatorioMedicamento.EXTRA_ID) ?: return
        val aviso = RecordatorioMedicamento.avisoPorId(context, id) ?: return

        val gestor = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            gestor.createNotificationChannel(NotificationChannel(
                RecordatorioMedicamento.CANAL,
                "Recordatorios de medicamentos",
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Avisos para tomar los medicamentos recetados" })
        }

        val verDetalle = PendingIntent.getActivity(
            context, id.hashCode(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(RecordatorioMedicamento.EXTRA_ITEM_RECETA, aviso.itemRecetaId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val versionPublica = NotificationCompat.Builder(context, RecordatorioMedicamento.CANAL)
            .setSmallIcon(R.drawable.ic_recetar)
            .setContentTitle("AppMedica")
            .setContentText("Tienes un recordatorio. Abre la app para ver el detalle.")
            .build()

        gestor.notify(id.hashCode(), NotificationCompat.Builder(context, RecordatorioMedicamento.CANAL)
            .setSmallIcon(R.drawable.ic_recetar)
            .setContentTitle(aviso.titulo)
            .setContentText(aviso.texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(aviso.texto))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(versionPublica)
            .setContentIntent(verDetalle)
            .addAction(R.drawable.ic_recetar, "Ver detalle", verDetalle)
            .setAutoCancel(true)
            .build())

        RecordatorioMedicamento.programar(context, aviso, LocalDateTime.now().plusMinutes(1))
    }
}
