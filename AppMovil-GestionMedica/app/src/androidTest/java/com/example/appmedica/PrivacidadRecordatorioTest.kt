package com.example.appmedica

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import com.example.appmedica.model.RolUsuario
import com.example.appmedica.utils.EstadoNotificaciones
import com.example.appmedica.utils.ReceptorMedicamento
import com.example.appmedica.utils.RecordatorioMedicamento
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class PrivacidadRecordatorioTest {
    @Test fun recordatorioOcultaMedicamentoYDosisEnSuVersionPublica() {
        val instrumentacion = InstrumentationRegistry.getInstrumentation()
        val contexto = instrumentacion.targetContext
        val gestor = contexto.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val permisoPrevio = contexto.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (Build.VERSION.SDK_INT >= 33 && !permisoPrevio) {
            instrumentacion.uiAutomation.grantRuntimePermission(contexto.packageName, Manifest.permission.POST_NOTIFICATIONS)
        }
        val manana = LocalDate.now().plusDays(1).toString()
        val aviso = RecordatorioMedicamento.Aviso("privacidad|10:00", "privacidad", "10:00",
            "Hora de tu medicamento", "Medicamento ficticio · dosis de prueba", manana, manana)
        try {
            EstadoNotificaciones.guardarPerfil(contexto, "privacidad", RolUsuario.PACIENTE, "p")
            RecordatorioMedicamento.sincronizar(contexto, listOf(aviso))
            ReceptorMedicamento().onReceive(contexto,
                Intent(contexto, ReceptorMedicamento::class.java).putExtra(RecordatorioMedicamento.EXTRA_ID, aviso.id))
            val limite = SystemClock.elapsedRealtime() + 3_000
            var notificacion = gestor.activeNotifications.firstOrNull { it.id == aviso.id.hashCode() }?.notification
            while (notificacion == null && SystemClock.elapsedRealtime() < limite) {
                SystemClock.sleep(50)
                notificacion = gestor.activeNotifications.firstOrNull { it.id == aviso.id.hashCode() }?.notification
            }
            val recibida = requireNotNull(notificacion)
            assertEquals(Notification.VISIBILITY_PRIVATE, recibida.visibility)
            assertEquals(aviso.texto, recibida.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
            val publica = requireNotNull(recibida.publicVersion)
            assertEquals("AppMedica", publica.extras.getCharSequence(Notification.EXTRA_TITLE).toString())
            assertEquals("Tienes un recordatorio. Abre la app para ver el detalle.",
                publica.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
            assertFalse(publica.extras.toString().contains(aviso.texto))
        } finally {
            gestor.cancel(aviso.id.hashCode())
            RecordatorioMedicamento.cancelarTodos(contexto)
            EstadoNotificaciones.borrarTodo(contexto)
        }
    }
}
