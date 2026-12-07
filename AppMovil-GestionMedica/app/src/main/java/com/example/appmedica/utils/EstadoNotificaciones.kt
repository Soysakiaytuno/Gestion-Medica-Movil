package com.example.appmedica.utils

import android.content.Context

object EstadoNotificaciones {
    private const val ARCHIVO = "estado_notificaciones"
    private const val MOSTRADOS = "mostrados"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)

    fun yaMostrado(context: Context, clave: String): Boolean =
        prefs(context).getStringSet(MOSTRADOS, emptySet())?.contains(clave) == true

    fun marcarMostrado(context: Context, clave: String) {
        val p = prefs(context)
        val nuevo = HashSet(p.getStringSet(MOSTRADOS, emptySet()) ?: emptySet())
        nuevo.add(clave)
        p.edit().putStringSet(MOSTRADOS, nuevo).apply()
    }
}