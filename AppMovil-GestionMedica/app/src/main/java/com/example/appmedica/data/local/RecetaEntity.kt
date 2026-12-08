package com.example.appmedica.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.appmedica.model.EstadoReceta

@Entity(tableName = "tipos_medicamento")
data class TipoMedicamentoEntity(
    @PrimaryKey val id: String,
    val nombre: String,
    val unidadConcentracion: String?,
    val unidadCantidad: String
)

@Entity(
    tableName = "medicamentos",
    foreignKeys = [ForeignKey(entity = TipoMedicamentoEntity::class, parentColumns = ["id"],
        childColumns = ["tipoId"], onDelete = ForeignKey.RESTRICT)],
    indices = [Index("tipoId")]
)
data class MedicamentoEntity(
    @PrimaryKey val id: String,
    val tipoId: String,
    val nombre: String
)

@Entity(
    tableName = "recetas",
    foreignKeys = [ForeignKey(entity = PacienteEntity::class, parentColumns = ["id"],
        childColumns = ["pacienteId"], onDelete = ForeignKey.RESTRICT)],
    indices = [Index("pacienteId")]
)
data class RecetaEntity(
    @PrimaryKey val id: String,
    val pacienteId: String,
    val medicoUid: String,
    val fecha: String,
    val notas: String,
    val estado: EstadoReceta,
    val creadoEn: String
)

@Entity(
    tableName = "item_receta",
    foreignKeys = [
        ForeignKey(entity = RecetaEntity::class, parentColumns = ["id"],
            childColumns = ["recetaId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = MedicamentoEntity::class, parentColumns = ["id"],
            childColumns = ["medicamentoId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [Index("recetaId"), Index("medicamentoId")]
)
data class ItemRecetaEntity(
    @PrimaryKey val id: String,
    val recetaId: String,
    val medicamentoId: String,
    val concentracion: Double?,
    val cantidad: Double,
    val frecuencia: String,
    val fechaInicio: String,
    val fechaFin: String,
    val notas: String
)

@Entity(
    tableName = "horas",
    foreignKeys = [ForeignKey(entity = ItemRecetaEntity::class, parentColumns = ["id"],
        childColumns = ["itemRecetaId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("itemRecetaId")]
)
data class HoraEntity(
    @PrimaryKey val id: String,
    val itemRecetaId: String,
    val hora: String
)

data class ItemConHoras(
    @Embedded val item: ItemRecetaEntity,
    @Relation(parentColumn = "id", entityColumn = "itemRecetaId") val horas: List<HoraEntity>
)

data class RecetaCompleta(
    @Embedded val receta: RecetaEntity,
    @Relation(entity = ItemRecetaEntity::class, parentColumn = "id", entityColumn = "recetaId")
    val items: List<ItemConHoras>
)
