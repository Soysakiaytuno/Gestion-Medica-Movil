package com.example.appmedica.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "pacientes",
    indices = [Index(value = ["ci"], unique = true), Index(value = ["email"], unique = true)]
)
data class PacienteEntity(
    @PrimaryKey val id: String,
    val nombre: String,
    val apellidoPaterno: String,
    val apellidoMaterno: String,
    val ci: String,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val email: String,
    val celular: String,
    val fechaNacimiento: String
)
