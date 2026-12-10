package com.example.apipm.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordatorioDao {

    @Query(
        "SELECT * FROM recordatorios " +
                "WHERE propietarioId = :propietario AND eliminado = 0 ORDER BY creadoEn ASC"
    )
    fun observarTodos(propietario: String): Flow<List<RecordatorioEntity>>

    // Filtro: solo completados o solo no completados.
    @Query(
        "SELECT * FROM recordatorios " +
                "WHERE propietarioId = :propietario AND eliminado = 0 AND completado = :completado " +
                "ORDER BY creadoEn ASC"
    )
    fun observarPorCompletado(propietario: String, completado: Boolean): Flow<List<RecordatorioEntity>>

    @Query("SELECT * FROM recordatorios WHERE id = :id AND eliminado = 0")
    fun observarPorId(id: String): Flow<RecordatorioEntity?>

    // Cantidad de cambios que aún no se confirmaron en el servicio.
    @Query(
        "SELECT COUNT(*) FROM recordatorios WHERE propietarioId = :propietario " +
                "AND estadoSincronizacion IN ('PENDIENTE', 'ERROR')"
    )
    fun observarCantidadPendientes(propietario: String): Flow<Int>

    // Incluye los marcados como eliminados (la sincronización los necesita).
    @Query("SELECT * FROM recordatorios WHERE id = :id")
    suspend fun obtenerPorId(id: String): RecordatorioEntity?

    @Query(
        "SELECT * FROM recordatorios WHERE propietarioId = :propietario " +
                "AND estadoSincronizacion IN ('PENDIENTE', 'ERROR') ORDER BY actualizadoEn ASC"
    )
    suspend fun obtenerNoSincronizados(propietario: String): List<RecordatorioEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(entidad: RecordatorioEntity)

    @Update
    suspend fun actualizar(entidad: RecordatorioEntity): Int

    @Delete
    suspend fun eliminar(entidad: RecordatorioEntity)

    @Query("DELETE FROM recordatorios WHERE id = :id")
    suspend fun eliminarPorId(id: String)

    // Solo actualiza si el registro no cambió mientras se sincronizaba.
    @Query(
        "UPDATE recordatorios SET estadoSincronizacion = :estado, remoteId = :remoteId, " +
                "ultimoError = :error WHERE id = :id AND actualizadoEn = :actualizadoEn"
    )
    suspend fun marcarResultadoSync(
        id: String,
        actualizadoEn: Long,
        estado: String,
        remoteId: String?,
        error: String?
    ): Int
}