package com.example.apipm.data

import com.example.apipm.Recordatorio
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

// Contrato de la fuente de datos. Los ViewModel dependen de esta interfaz
// y no de una implementación concreta.
interface RecordatorioRepositorio {

    // Emite la lista y vuelve a emitir cada vez que cambia.
    fun observarRecordatorios(): Flow<List<Recordatorio>>

    // Emite el recordatorio con ese id (null si no existe) y cada cambio posterior.
    fun observarRecordatorio(id: String): Flow<Recordatorio?>

    // Lectura puntual (se usa para precargar el formulario de edición).
    suspend fun obtenerRecordatorio(id: String): Recordatorio?

    // Crea o modifica: si el id ya existe, actualiza el mismo registro.
    suspend fun guardarRecordatorio(recordatorio: Recordatorio): Recordatorio

    suspend fun eliminarRecordatorio(id: String)

    // Sincronización con el servicio remoto
    val sincronizando: StateFlow<Boolean>
    val mensajeSincronizacion: StateFlow<String?>
    fun observarPendientes(): Flow<Int>
    fun sincronizarAhora()

    // Simulación de estados de la interfaz (menú «Simular»).
    val modoSimulacion: StateFlow<ModoSimulacion>
    fun cambiarModoSimulacion(modo: ModoSimulacion)
}