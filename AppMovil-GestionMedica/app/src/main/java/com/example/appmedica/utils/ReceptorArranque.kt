package com.example.appmedica.utils

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Al reiniciar el teléfono Android borra todas las alarmas. Sin esto, el
 * paciente dejaría de recibir recordatorios hasta la próxima vez que abra la
 * app, que en un tratamiento de varios días puede ser nunca.
 */
class ReceptorArranque : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val accion = intent.action
        if (accion != Intent.ACTION_BOOT_COMPLETED && accion != Intent.ACTION_MY_PACKAGE_REPLACED) return
        if (EstadoNotificaciones.leerPerfil(context) == null) return
        RecordatorioMedicamento.reprogramarTodos(context)
    }
}
