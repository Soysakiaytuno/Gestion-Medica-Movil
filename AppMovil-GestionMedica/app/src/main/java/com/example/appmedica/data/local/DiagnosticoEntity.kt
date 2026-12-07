package com.example.appmedica.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "diagnosticos", foreignKeys = [ForeignKey(
    entity = PacienteEntity::class, parentColumns = ["id"], childColumns = ["pacienteId"],
    onDelete = ForeignKey.RESTRICT
)], indices = [Index(value = ["pacienteId", "fecha"])])
data class DiagnosticoEntity(
    @PrimaryKey val id: String,
    val pacienteId: String,
    val fecha: String,
    val titulo: String,
    val descripcion: String,
    val version: Int,
    val creadoEn: String
)
