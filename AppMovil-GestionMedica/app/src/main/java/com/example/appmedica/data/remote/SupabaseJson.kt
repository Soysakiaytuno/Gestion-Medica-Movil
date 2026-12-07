package com.example.appmedica.data.remote

import com.google.gson.GsonBuilder

object SupabaseJson {
    val gson = GsonBuilder().serializeNulls()
        .registerTypeAdapter(DatosMedicosDto::class.java, DatosMedicosDeserializer())
        .create()
}
