package com.example.appmedica.utils

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.appmedica.data.remote.CitaDto
import com.example.appmedica.data.remote.DatosMedicosDto
import com.example.appmedica.data.remote.SupabaseClient
import com.example.appmedica.model.Cita
import com.example.appmedica.model.EstadoCita
import com.example.appmedica.model.RolUsuario
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.example.appmedica.repository.comprobarCuentaActual
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.CancellationException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class RevisionCitasWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val contexto = applicationContext
        val perfil = EstadoNotificaciones.leerPerfil(contexto) ?: return Result.success()
        try {
            val auth = FirebaseAuth.getInstance()
            val disponible = comprobarCuentaActual(perfil.uid, { auth.currentUser?.uid }, { auth.currentUser?.reload()?.await() })
            if (!disponible) {
                withContext(NonCancellable) { LimpiezaSesionLocal.limpiarGuardada(contexto, perfil) }
                return Result.success()
            }
            val datos = SupabaseClient.crear().datos(SupabaseClient.token(perfil.uid))
            if (isStopped || EstadoNotificaciones.leerPerfil(contexto) != perfil) return Result.success()
            if (perfil.rol == RolUsuario.PACIENTE) {
                revisarPaciente(contexto, perfil, datos)
            } else {
                revisarMedico(contexto, datos)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: FirebaseAuthInvalidUserException) {
            withContext(NonCancellable) { LimpiezaSesionLocal.limpiarGuardada(contexto, perfil) }
        } catch (e: Exception) {
            // Sin conexión o sesión no disponible: se vuelve a intentar en la siguiente revisión
        }
        return Result.success()
    }

    private fun revisarPaciente(contexto: Context, perfil: PerfilGuardado, datos: DatosMedicosDto) {
        val pacienteId = perfil.pacienteId?.takeIf { it.isNotBlank() } ?: return
        val citas = datos.citas.filter { it.pacienteId == pacienteId }

        // Aviso 1: cita nueva pendiente de aceptar o rechazar
        citas.filter { it.estado == EstadoCita.PENDIENTE && esFutura(it) }.forEach { c ->
            val clave = "nueva|${c.id}|${c.fecha}|${c.hora}"
            if (!EstadoNotificaciones.avisoRegistrado(contexto, clave)) {
                EstadoNotificaciones.registrarAviso(contexto, clave)
                Notificaciones.mostrarNuevaCita(contexto, c.id, c.motivo, c.fecha, c.hora)
            }
        }

        // Reprograma las alarmas de las aceptadas (también tras reiniciar el teléfono)
        val aceptadas = citas.filter { it.estado == EstadoCita.ACEPTADA }
        aceptadas.forEach { Recordatorio.programarRecordatorios(contexto, it.aCita()) }
        val ids = aceptadas.map { it.id }.toSet()
        (EstadoNotificaciones.programadas(contexto) - ids).forEach {
            Recordatorio.cancelarRecordatorios(contexto, it)
        }
    }

    private fun revisarMedico(contexto: Context, datos: DatosMedicosDto) {
        // Aviso 2: el paciente aceptó o rechazó una cita
        datos.citas.filter { it.estado != EstadoCita.PENDIENTE && esFutura(it) }.forEach { c ->
            val clave = "resp|${c.id}|${c.estado}|${c.fecha}|${c.hora}"
            if (!EstadoNotificaciones.avisoRegistrado(contexto, clave)) {
                EstadoNotificaciones.registrarAviso(contexto, clave)
                val paciente = datos.pacientes.firstOrNull { it.id == c.pacienteId }
                    ?.let { "${it.nombre} ${it.apellidoPaterno}".trim() }
                    ?.takeIf { it.isNotBlank() } ?: "El paciente"
                Notificaciones.mostrarRespuesta(
                    contexto, c.id, paciente, c.estado == EstadoCita.ACEPTADA,
                    c.motivo, c.fecha, c.hora
                )
            }
        }
    }

    private fun esFutura(c: CitaDto): Boolean = runCatching {
        LocalDateTime.of(LocalDate.parse(c.fecha), LocalTime.parse(c.hora)).isAfter(LocalDateTime.now())
    }.getOrDefault(true)

    private fun CitaDto.aCita() = Cita(
        id = id, pacienteId = pacienteId, fecha = fecha, hora = hora, motivo = motivo, estado = estado
    )
}

object RevisionCitas {
    private const val PERIODICA = "revision_citas_periodica"
    private const val INMEDIATA = "revision_citas_inmediata"

    fun activar(context: Context) {
        val manager = WorkManager.getInstance(context.applicationContext)
        val restricciones = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        // Cada ~15 minutos, aunque la app esté cerrada
        manager.enqueueUniquePeriodicWork(
            PERIODICA,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<RevisionCitasWorker>(15, TimeUnit.MINUTES)
                .setConstraints(restricciones).build()
        )
        // Una revisión inmediata al abrir la app
        manager.enqueueUniqueWork(
            INMEDIATA,
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<RevisionCitasWorker>().setConstraints(restricciones).build()
        )
    }

    fun desactivarYEsperar(context: Context) {
        val manager = WorkManager.getInstance(context.applicationContext)
        manager.cancelUniqueWork(PERIODICA).result.get()
        manager.cancelUniqueWork(INMEDIATA).result.get()
    }

    fun desactivar(context: Context) {
        val manager = WorkManager.getInstance(context.applicationContext)
        manager.cancelUniqueWork(PERIODICA)
        manager.cancelUniqueWork(INMEDIATA)
    }
}