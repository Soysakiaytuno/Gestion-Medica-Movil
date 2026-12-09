package com.example.appmedica.utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.appmedica.model.EstadoReceta
import com.example.appmedica.model.Medicamento
import com.example.appmedica.model.Receta
import com.example.appmedica.model.TipoMedicamento
import com.example.appmedica.model.dosis
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Recordatorios de toma de medicamentos, programados en el propio teléfono con
 * AlarmManager. No hay push: el servidor no se entera de nada de esto.
 *
 * Una cita es una alarma única; una hora de receta se repite todos los días
 * hasta fecha_fin, y AlarmManager no sabe repetir con precisión. Por eso aquí
 * solo se programa la PRÓXIMA toma de cada horario, y el receptor programa la
 * siguiente cuando suena.
 *
 * Los avisos vigentes se guardan en SharedPreferences porque después de un
 * reinicio no hay sesión abierta ni base de Room accesible: el receptor de
 * arranque los reprograma leyendo de ahí.
 */
object RecordatorioMedicamento {
    const val CANAL = "medicamentos_recordatorio"
    const val EXTRA_ID = "aviso_id"
    const val EXTRA_ITEM_RECETA = "item_receta_id"
    private const val PREFS = "recordatorios_medicamentos"
    private const val CLAVE = "avisos"

    /** Un horario concreto de un medicamento, con todo lo necesario para avisar. */
    data class Aviso(
        val id: String,
        val itemRecetaId: String,
        val hora: String,
        val titulo: String,
        val texto: String,
        val fechaInicio: String,
        val fechaFin: String
    )

    /**
     * Traduce las recetas a avisos. Solo entran las ACTIVAS y los tratamientos
     * que todavía no vencieron: es la misma condición que valida el servidor.
     */
    fun avisosDe(
        recetas: List<Receta>,
        medicamentos: List<Medicamento>,
        tipos: List<TipoMedicamento>,
        hoy: String
    ): List<Aviso> = recetas
        .filter { it.estado == EstadoReceta.ACTIVA }
        .flatMap { receta -> receta.items.map { receta to it } }
        .filter { (_, item) -> item.fechaFin >= hoy }
        .flatMap { (receta, item) ->
            val medicamento = medicamentos.firstOrNull { it.id == item.medicamentoId }
            val tipo = tipos.firstOrNull { it.id == medicamento?.tipoId }
            val detalle = buildString {
                append(medicamento?.nombre ?: "Tu medicamento").append(" · ").append(item.dosis(tipo))
                val notas = item.notas.ifBlank { receta.notas }
                if (notas.isNotBlank()) append(" · ").append(notas)
            }
            item.horas.map { hora ->
                // El id de la fila de horas es estable: sirve de identificador de alarma.
                Aviso("${item.id}|$hora", item.id, hora, "Hora de tu medicamento", detalle,
                    item.fechaInicio, item.fechaFin)
            }
        }

    /** Deja programado exactamente este conjunto de avisos y cancela lo demás. */
    fun sincronizar(context: Context, avisos: List<Aviso>) {
        if (EstadoNotificaciones.leerPerfil(context) == null) return
        val anteriores = leer(context).map { it.id }.toSet()
        val vigentes = avisos.associateBy { it.id }
        (anteriores - vigentes.keys).forEach { cancelar(context, it) }
        guardar(context, avisos)
        avisos.forEach { programar(context, it) }
    }

    /** Tras un reinicio del teléfono las alarmas se pierden: se vuelven a poner. */
    fun reprogramarTodos(context: Context) {
        leer(context).forEach { programar(context, it) }
    }

    /** Al cerrar sesion no deben quedar alarmas de la cuenta anterior. */
    fun cancelarTodos(context: Context) {
        leer(context).forEach { cancelar(context, it.id) }
        check(prefs(context).edit().clear().commit()) { "No se pudieron limpiar los recordatorios de medicamentos" }
    }

    fun avisoPorId(context: Context, id: String): Aviso? = leer(context).firstOrNull { it.id == id }

    /** Programa la próxima toma. Si ya no quedan, cancela lo que hubiera. */
    fun programar(context: Context, aviso: Aviso, ahora: LocalDateTime = LocalDateTime.now()) {
        if (EstadoNotificaciones.leerPerfil(context) == null) return
        val momento = proximaToma(aviso, ahora)
        if (momento == null) {
            cancelar(context, aviso.id)
            return
        }
        val controlador = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val cuando = momento.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val pendiente = PendingIntent.getBroadcast(
            context, aviso.id.hashCode(),
            Intent(context, ReceptorMedicamento::class.java).putExtra(EXTRA_ID, aviso.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        // Sin permiso de alarma exacta se usa una aproximada: puede correrse unos minutos.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !controlador.canScheduleExactAlarms()) {
            controlador.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cuando, pendiente)
        } else {
            controlador.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cuando, pendiente)
        }
    }

    fun cancelar(context: Context, id: String) {
        val controlador = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendiente = PendingIntent.getBroadcast(
            context, id.hashCode(),
            Intent(context, ReceptorMedicamento::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        controlador.cancel(pendiente)
        pendiente.cancel()
    }

    /** Siguiente momento de toma, o null si el tratamiento ya terminó. */
    fun proximaToma(aviso: Aviso, ahora: LocalDateTime): LocalDateTime? = runCatching {
        val hora = LocalTime.parse(aviso.hora)
        val inicio = LocalDate.parse(aviso.fechaInicio)
        val fin = LocalDate.parse(aviso.fechaFin)
        val hoy = ahora.toLocalDate()
        var dia = if (inicio.isAfter(hoy)) inicio else hoy
        // Si la hora de hoy ya pasó, toca mañana.
        if (dia == hoy && !hora.isAfter(ahora.toLocalTime())) dia = dia.plusDays(1)
        if (dia.isAfter(fin)) null else LocalDateTime.of(dia, hora)
    }.getOrNull()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun guardar(context: Context, avisos: List<Aviso>) {
        val lista = JSONArray()
        avisos.forEach { aviso ->
            lista.put(JSONObject()
                .put("id", aviso.id).put("itemRecetaId", aviso.itemRecetaId).put("hora", aviso.hora)
                .put("titulo", aviso.titulo).put("texto", aviso.texto)
                .put("fechaInicio", aviso.fechaInicio).put("fechaFin", aviso.fechaFin))
        }
        prefs(context).edit().putString(CLAVE, lista.toString()).apply()
    }

    private fun leer(context: Context): List<Aviso> = runCatching {
        val texto = prefs(context).getString(CLAVE, null) ?: return emptyList()
        val lista = JSONArray(texto)
        (0 until lista.length()).map { i ->
            val o = lista.getJSONObject(i)
            Aviso(o.getString("id"), o.optString("itemRecetaId"), o.getString("hora"), o.getString("titulo"),
                o.getString("texto"), o.getString("fechaInicio"), o.getString("fechaFin"))
        }
    }.getOrDefault(emptyList())
}
