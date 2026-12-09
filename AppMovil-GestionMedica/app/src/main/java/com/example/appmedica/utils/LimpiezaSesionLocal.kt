package com.example.appmedica.utils

import android.app.NotificationManager
import android.content.Context
import com.example.appmedica.data.local.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LimpiezaSesionLocal(context: Context, private val database: AppDatabase) {
    private val contexto = context.applicationContext

    companion object {
        suspend fun limpiarGuardada(context: Context, perfil: PerfilGuardado) = withContext(Dispatchers.IO) {
            if (EstadoNotificaciones.leerPerfil(context) != perfil) return@withContext
            val db = AppDatabase.paraSesion(context, "${perfil.uid}|${perfil.rol}|${perfil.pacienteId}")
            try { LimpiezaSesionLocal(context, db).ejecutar() } finally { db.close() }
        }
    }

    suspend fun ejecutar() = withContext(Dispatchers.IO) {
        EstadoNotificaciones.borrarPerfil(contexto)
        RevisionCitas.desactivarYEsperar(contexto)
        Recordatorio.cancelarTodos(contexto)
        RecordatorioMedicamento.cancelarTodos(contexto)
        EstadoNotificaciones.borrarTodo(contexto)
        (contexto.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancelAll()
        database.clearAllTables()
    }
}
