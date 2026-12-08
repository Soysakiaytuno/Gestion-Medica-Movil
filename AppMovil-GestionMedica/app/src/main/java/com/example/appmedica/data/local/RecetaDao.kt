package com.example.appmedica.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogoDao {
    @Query("SELECT * FROM tipos_medicamento ORDER BY nombre")
    fun observarTipos(): Flow<List<TipoMedicamentoEntity>>

    @Query("SELECT * FROM medicamentos ORDER BY nombre")
    fun observarMedicamentos(): Flow<List<MedicamentoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTipos(tipos: List<TipoMedicamentoEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarMedicamentos(medicamentos: List<MedicamentoEntity>)

    @Query("DELETE FROM tipos_medicamento")
    suspend fun vaciarTipos()

    @Query("DELETE FROM medicamentos")
    suspend fun vaciarMedicamentos()
}

@Dao
interface RecetaDao {
    @Transaction
    @Query("SELECT * FROM recetas WHERE pacienteId = :pacienteId ORDER BY fecha DESC, creadoEn DESC, id")
    fun observarPorPaciente(pacienteId: String): Flow<List<RecetaCompleta>>

    @Transaction
    @Query("SELECT * FROM recetas ORDER BY fecha DESC, creadoEn DESC, id")
    fun observarTodas(): Flow<List<RecetaCompleta>>

    @Transaction
    @Query("SELECT * FROM recetas WHERE id = :id")
    suspend fun porId(id: String): RecetaCompleta?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarRecetas(recetas: List<RecetaEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarItems(items: List<ItemRecetaEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarHoras(horas: List<HoraEntity>)

    @Query("DELETE FROM horas")
    suspend fun vaciarHoras()

    @Query("DELETE FROM item_receta")
    suspend fun vaciarItems()

    @Query("DELETE FROM recetas")
    suspend fun vaciarRecetas()
}
