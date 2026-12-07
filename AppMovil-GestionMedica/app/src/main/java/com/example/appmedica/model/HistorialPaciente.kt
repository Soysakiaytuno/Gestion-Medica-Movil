package com.example.appmedica.model

/** Modelo de lectura de la pantalla; no forma parte de la entidad de pacientes. */
data class HistorialPaciente(val paciente: Paciente, val diagnosticos: List<Diagnostico>)
