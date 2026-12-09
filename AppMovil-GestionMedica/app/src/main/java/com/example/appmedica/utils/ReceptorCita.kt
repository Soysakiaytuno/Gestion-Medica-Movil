package com.example.appmedica.utils

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReceptorCita : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val citaId = intent.getStringExtra("EXTRA_CITA_ID") ?: return
        if (EstadoNotificaciones.leerPerfil(context) == null || citaId !in EstadoNotificaciones.programadas(context)) return
        // Las alarmas antiguas de 5 h no traen tipo: se ignoran
        val tipo = intent.getStringExtra("EXTRA_TIPO") ?: return
        val motivo = intent.getStringExtra("EXTRA_MOTIVO") ?: "Consulta médica"
        val hora = intent.getStringExtra("EXTRA_HORA_CITA") ?: ""
        val fecha = intent.getStringExtra("EXTRA_FECHA_CITA") ?: ""

        Notificaciones.mostrarRecordatorio(context, tipo, citaId, motivo, fecha, hora)
    }
}