package com.example.apipm.data.sync

import com.example.apipm.EstadoSincronizacion
import com.example.apipm.data.local.RecordatorioDao
import com.example.apipm.data.local.RecordatorioEntity
import com.example.apipm.data.mapper.toDto
import com.example.apipm.data.mapper.toEntity
import com.example.apipm.data.remote.FuenteRemotaRecordatorios
import com.example.apipm.data.remote.RecordatorioDto
import com.example.apipm.data.remote.ResultadoRemoto
import com.example.apipm.data.remote.descripcionError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Envía a la fuente remota los cambios pendientes y descarga lo nuevo.
// Un único trabajador consume las solicitudes: nunca hay dos sincronizaciones
// a la vez y las solicitudes repetidas mientras se sincroniza se fusionan en una.
class SincronizadorRecordatorios(
    private val dao: RecordatorioDao,
    private val remota: FuenteRemotaRecordatorios,
    private val conectividad: ObservadorConectividad,
    private val propietarioId: String,
    alcance: CoroutineScope
) {
    private val solicitudes = Channel<Unit>(Channel.CONFLATED)

    private val _sincronizando = MutableStateFlow(false)
    val sincronizando: StateFlow<Boolean> = _sincronizando.asStateFlow()

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    init {
        // Trabajador único.
        alcance.launch {
            for (solicitud in solicitudes) {
                try {
                    ejecutarCiclo()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _mensaje.value = "Error inesperado al sincronizar: ${e.message}"
                }
            }
        }
        // Al recuperar la conexión se solicita una sincronización.
        alcance.launch {
            conectividad.conexion.collect { hayConexion ->
                if (hayConexion) solicitarSincronizacion()
            }
        }
        // Al iniciar la aplicación.
        solicitarSincronizacion()
    }

    // Se puede llamar desde cualquier evento: si ya hay una pendiente, se fusiona.
    fun solicitarSincronizacion() {
        solicitudes.trySend(Unit)
    }

    private suspend fun ejecutarCiclo() {
        _sincronizando.value = true
        try {
            if (!conectividad.hayConexion()) {
                _mensaje.value = "Sin conexión: los cambios quedan pendientes."
                return
            }

            val pendientes = dao.obtenerNoSincronizados(propietarioId)
            var sincronizados = 0
            var conError = 0
            var cortado = false
            var motivo = ""

            for (entidad in pendientes) {
                val resultado: ResultadoRemoto<*> =
                    if (entidad.eliminado) {
                        remota.eliminar(entidad.id)
                    } else {
                        remota.guardar(entidad.toDto())
                    }

                when (resultado) {
                    is ResultadoRemoto.Exito<*> -> {
                        if (entidad.eliminado) {
                            // Confirmado en el servicio: se elimina definitivamente.
                            dao.eliminarPorId(entidad.id)
                        } else {
                            val remoteId = (resultado.datos as? RecordatorioDto)?.remoteId
                                ?: entidad.remoteId
                            dao.marcarResultadoSync(
                                id = entidad.id,
                                actualizadoEn = entidad.actualizadoEn,
                                estado = EstadoSincronizacion.SINCRONIZADO.name,
                                remoteId = remoteId,
                                error = null
                            )
                        }
                        sincronizados++
                    }

                    is ResultadoRemoto.Timeout, is ResultadoRemoto.SinConexion -> {
                        // Falla la conexión: sigue pendiente y se detiene el ciclo.
                        motivo = resultado.descripcionError().orEmpty()
                        marcar(entidad, EstadoSincronizacion.PENDIENTE, motivo)
                        cortado = true
                    }

                    else -> {
                        // El servicio respondió con un error: queda en estado de error.
                        marcar(entidad, EstadoSincronizacion.ERROR, resultado.descripcionError())
                        conError++
                    }
                }
                if (cortado) break
            }

            if (!cortado) {
                // Descarga lo que haya en el servicio (sin duplicar por id).
                val descarga = remota.obtenerTodos()
                if (descarga is ResultadoRemoto.Exito) {
                    importar(descarga.datos)
                }
            }

            val restantes = dao.obtenerNoSincronizados(propietarioId).size
            _mensaje.value = when {
                cortado -> "Sin respuesta del servicio ($motivo): $restantes cambios pendientes."
                conError > 0 -> "Sincronización con errores: $sincronizados enviados, $conError con error."
                sincronizados > 0 -> "Sincronización completada: $sincronizados cambios enviados."
                else -> "Todo está sincronizado."
            }
        } finally {
            _sincronizando.value = false
        }
    }

    private suspend fun marcar(
        entidad: RecordatorioEntity,
        estado: EstadoSincronizacion,
        error: String?
    ) {
        // Solo se aplica si el registro no cambió mientras se sincronizaba.
        dao.marcarResultadoSync(
            id = entidad.id,
            actualizadoEn = entidad.actualizadoEn,
            estado = estado.name,
            remoteId = entidad.remoteId,
            error = error
        )
    }

    // Agrega lo que solo existe en el servicio y actualiza lo ya sincronizado si es más nuevo.
    // Los cambios locales pendientes nunca se pisan.
    private suspend fun importar(remotos: List<RecordatorioDto>) {
        for (dto in remotos) {
            val local = dao.obtenerPorId(dto.id)
            when {
                local == null ->
                    dao.insertar(dto.toEntity(propietarioId, creadoEn = dto.actualizadoEn))

                local.estadoSincronizacion == EstadoSincronizacion.SINCRONIZADO &&
                        !local.eliminado &&
                        dto.actualizadoEn > local.actualizadoEn ->
                    dao.insertar(dto.toEntity(local.propietarioId, local.creadoEn))
            }
        }
    }
}