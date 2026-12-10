package com.example.apipm.data.remote

// Contrato de la fuente remota. El repositorio depende de esta interfaz,
// no de Retrofit: otra implementación (por ejemplo Firebase) puede reemplazarla.
interface FuenteRemotaRecordatorios {
    suspend fun obtenerTodos(): ResultadoRemoto<List<RecordatorioDto>>
    suspend fun guardar(recordatorio: RecordatorioDto): ResultadoRemoto<RecordatorioDto>
    suspend fun eliminar(id: String): ResultadoRemoto<Unit>
}