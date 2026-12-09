package com.example.appmedica.utils

import android.content.Context
import com.example.appmedica.model.RolUsuario

data class PerfilGuardado(val uid: String, val rol: RolUsuario, val pacienteId: String?)

object EstadoNotificaciones {
    private const val ARCHIVO = "estado_notificaciones"
    private const val MOSTRADOS = "mostrados"
    private const val AVISOS = "avisos"
    private const val PROGRAMADAS = "programadas"
    private const val PERFIL_UID = "perfil_uid"
    private const val PERFIL_ROL = "perfil_rol"
    private const val PERFIL_PACIENTE = "perfil_paciente"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)

    private fun conjunto(context: Context, nombre: String): Set<String> =
        prefs(context).getStringSet(nombre, emptySet()) ?: emptySet()

    @Synchronized
    private fun agregar(context: Context, nombre: String, valor: String) {
        val nuevo = HashSet(conjunto(context, nombre))
        nuevo.add(valor)
        prefs(context).edit().putStringSet(nombre, nuevo).apply()
    }

    @Synchronized
    private fun quitar(context: Context, nombre: String, valor: String) {
        val nuevo = HashSet(conjunto(context, nombre))
        nuevo.remove(valor)
        prefs(context).edit().putStringSet(nombre, nuevo).apply()
    }

    // Recordatorios (00:01 y 3 h) ya mostrados
    fun yaMostrado(context: Context, clave: String) = conjunto(context, MOSTRADOS).contains(clave)
    fun marcarMostrado(context: Context, clave: String) = agregar(context, MOSTRADOS, clave)

    // Avisos de "nueva cita" y "respuesta" ya enviados
    fun avisoRegistrado(context: Context, clave: String) = conjunto(context, AVISOS).contains(clave)
    fun registrarAviso(context: Context, clave: String) = agregar(context, AVISOS, clave)

    // Citas con alarmas programadas (para poder cancelarlas al cerrar sesión)
    fun programadas(context: Context): Set<String> = HashSet(conjunto(context, PROGRAMADAS))
    fun agregarProgramada(context: Context, citaId: String) = agregar(context, PROGRAMADAS, citaId)
    fun quitarProgramada(context: Context, citaId: String) = quitar(context, PROGRAMADAS, citaId)

    // Perfil mínimo para que el Worker sepa quién es (y qué revisar)
    fun guardarPerfil(context: Context, uid: String, rol: RolUsuario, pacienteId: String?) {
        prefs(context).edit()
            .putString(PERFIL_UID, uid)
            .putString(PERFIL_ROL, rol.name)
            .putString(PERFIL_PACIENTE, pacienteId)
            .apply()
    }

    fun leerPerfil(context: Context): PerfilGuardado? {
        val p = prefs(context)
        val uid = p.getString(PERFIL_UID, null) ?: return null
        val rol = runCatching { RolUsuario.valueOf(p.getString(PERFIL_ROL, "") ?: "") }.getOrNull()
            ?: return null
        return PerfilGuardado(uid, rol, p.getString(PERFIL_PACIENTE, null))
    }

    fun borrarTodo(context: Context) {
        check(prefs(context).edit().clear().commit()) { "No se pudo limpiar el estado de notificaciones" }
    }

    fun borrarPerfil(context: Context) {
        check(prefs(context).edit()
            .remove(PERFIL_UID).remove(PERFIL_ROL).remove(PERFIL_PACIENTE)
            .commit()) { "No se pudo limpiar el perfil local" }
    }
}