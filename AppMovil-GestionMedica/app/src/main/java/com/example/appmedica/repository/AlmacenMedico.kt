package com.example.appmedica.repository

import androidx.room.withTransaction
import com.example.appmedica.data.local.AppDatabase
import com.example.appmedica.data.remote.DatosMedicosDto
import com.example.appmedica.data.remote.SupabaseApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import java.io.IOException

class AlmacenMedico(
    val database: AppDatabase,
    private val api: () -> SupabaseApi,
    private val token: suspend () -> String
) {
    val reloj = RelojCitas()
    private val mutex = Mutex()

    suspend fun actualizar() = ejecutar { datos(it) }

    suspend fun ejecutar(operacion: suspend SupabaseApi.(String) -> DatosMedicosDto) = mutex.withLock {
        val datos = try {
            api().operacion(token())
        } catch (e: CancellationException) { throw e
        } catch (e: HttpException) {
            val mensaje = when (e.code()) {
                401 -> "No se pudo verificar tu sesión. Vuelve a iniciar sesión."
                403 -> "Tu cuenta no permite realizar esta acción. Si necesitas ayuda, contacta al responsable."
                409 -> "La información cambió o ya está registrada. Actualiza la lista antes de intentarlo de nuevo."
                400 -> "Revisa los datos ingresados e inténtalo de nuevo."
                else -> "El servicio no está disponible en este momento. Inténtalo más tarde."
            }
            throw ErrorOperacion(mensaje, e)
        } catch (e: IOException) {
            throw ErrorOperacion("No pudimos confirmar la respuesta. Revisa tu conexión y actualiza la lista antes de repetir la acción.", e)
        } catch (e: ErrorOperacion) {
            throw e
        } catch (e: Exception) {
            throw ErrorOperacion("No se pudo completar la acción. Inténtalo más tarde; si el problema continúa, contacta al responsable.", e)
        }
        try {
            val diagnosticos = requireNotNull(datos.diagnosticos) { "Falta la colección de diagnósticos" }
                .map { it.toEntity() }
            if (datos.tiposMedicamento == null || datos.medicamentos == null || datos.recetas == null) {
                throw ErrorOperacion("No se pudieron cargar los tratamientos. Inténtalo más tarde; " +
                    "si el problema continúa, contacta a soporte.",
                    IllegalStateException("La respuesta no incluye el catálogo de medicamentos y las recetas"))
            }
            val tipos = datos.tiposMedicamento.map { it.toEntity() }
            val medicamentos = datos.medicamentos.map { it.toEntity() }
            val recetas = datos.recetas
            val items = recetas.flatMap { it.items.orEmpty() }
            val horas = items.flatMap { item -> item.horas.orEmpty().map { it.toEntity(item.id) } }
            database.withTransaction {
                database.recetaDao().vaciarHoras()
                database.recetaDao().vaciarItems()
                database.recetaDao().vaciarRecetas()
                database.catalogoDao().vaciarMedicamentos()
                database.catalogoDao().vaciarTipos()
                database.diagnosticoDao().vaciar()
                database.citaDao().vaciar()
                database.pacienteDao().vaciar()
                database.pacienteDao().insertarTodos(datos.pacientes.map { it.toEntity() })
                database.citaDao().insertarTodas(datos.citas.map { it.toEntity() })
                database.diagnosticoDao().insertarTodos(diagnosticos)
                database.catalogoDao().insertarTipos(tipos)
                database.catalogoDao().insertarMedicamentos(medicamentos)
                database.recetaDao().insertarRecetas(recetas.map { it.toEntity() })
                database.recetaDao().insertarItems(items.map { it.toEntity() })
                database.recetaDao().insertarHoras(horas)
            }
            reloj.confirmar(datos.servidorAhora)
        } catch (e: CancellationException) { throw e
        } catch (e: ErrorOperacion) { throw e
        } catch (e: Exception) {
            throw ErrorOperacion("No se pudieron mostrar los últimos cambios. Desliza hacia abajo para actualizar antes de repetir la acción.", e)
        }
    }
}
