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

/**
 * Avisa de una toma y deja programada la del día siguiente. Esa segunda parte
 * es la que convierte una alarma suelta en un tratamiento diario.
 */
class ReceptorMedicamento : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (EstadoNotificaciones.leerPerfil(context) == null) return
        val id = intent.getStringExtra(RecordatorioMedicamento.EXTRA_ID) ?: return
        // Si la receta se suspendió o se borró, el aviso ya no está guardado.
        val aviso = RecordatorioMedicamento.avisoPorId(context, id) ?: return

        val gestor = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            gestor.createNotificationChannel(NotificationChannel(
                RecordatorioMedicamento.CANAL,
                "Recordatorios de medicamentos",
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Avisos para tomar los medicamentos recetados" })
        }

        // Lleva al detalle de este medicamento, no solo a abrir la app.
        val verDetalle = PendingIntent.getActivity(
            context, id.hashCode(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(RecordatorioMedicamento.EXTRA_ITEM_RECETA, aviso.itemRecetaId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        gestor.notify(id.hashCode(), NotificationCompat.Builder(context, RecordatorioMedicamento.CANAL)
            .setSmallIcon(R.drawable.ic_recetar)
            .setContentTitle(aviso.titulo)
            .setContentText(aviso.texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(aviso.texto))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(verDetalle)
            .addAction(R.drawable.ic_recetar, "Ver detalle", verDetalle)
            .setAutoCancel(true)
            .build())

        // La de mañana, salvo que el tratamiento termine hoy.
        RecordatorioMedicamento.programar(context, aviso, LocalDateTime.now().plusMinutes(1))
    }
}
