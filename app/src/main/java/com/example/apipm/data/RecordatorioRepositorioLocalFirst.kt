package com.example.apipm.data

import com.example.apipm.EstadoSincronizacion
import com.example.apipm.Recordatorio
import com.example.apipm.data.local.PROPIETARIO_LOCAL
import com.example.apipm.data.local.RecordatorioDao
import com.example.apipm.data.mapper.toDomain
import com.example.apipm.data.mapper.toEntity
import com.example.apipm.data.sync.SincronizadorRecordatorios
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.io.IOException

// Local-first: Room es la fuente de verdad y la interfaz solo lee de aquí.
// Cada cambio se guarda primero en Room (funciona sin conexión) y luego
// se pide una sincronización en segundo plano.
class RecordatorioRepositorioLocalFirst(
    private val dao: RecordatorioDao,
    private val sincronizador: SincronizadorRecordatorios,
    private val propietarioId: String = PROPIETARIO_LOCAL
) : RecordatorioRepositorio {

    private val _modoSimulacion = MutableStateFlow(ModoSimulacion.NORMAL)
    override val modoSimulacion: StateFlow<ModoSimulacion> = _modoSimulacion.asStateFlow()

    override val sincronizando: StateFlow<Boolean> = sincronizador.sincronizando
    override val mensajeSincronizacion: StateFlow<String?> = sincronizador.mensaje

    override fun observarPendientes(): Flow<Int> = dao.observarCantidadPendientes(propietarioId)

    override fun sincronizarAhora() {
        sincronizador.solicitarSincronizacion()
    }

    override fun observarRecordatorios(): Flow<List<Recordatorio>> = flow {
        if (_modoSimulacion.value == ModoSimulacion.ERROR_CARGA) {
            throw IOException("Error simulado: no se pudieron cargar los recordatorios")
        }
        emitAll(
            combine(dao.observarTodos(propietarioId), _modoSimulacion) { entidades, modo ->
                if (modo == ModoSimulacion.VACIO) {
                    emptyList<Recordatorio>()
                } else {
                    entidades.map { it.toDomain() }
                }
            }
        )
    }

    override fun observarRecordatorio(id: String): Flow<Recordatorio?> = flow<Recordatorio?> {
        if (_modoSimulacion.value == ModoSimulacion.ERROR_CARGA) {
            throw IOException("Error simulado: no se pudo cargar el recordatorio")
        }
        emitAll(dao.observarPorId(id).map { it?.toDomain() })
    }

    override suspend fun obtenerRecordatorio(id: String): Recordatorio? {
        if (_modoSimulacion.value == ModoSimulacion.ERROR_CARGA) {
            throw IOException("Error simulado: no se pudo cargar el recordatorio")
        }
        return dao.obtenerPorId(id)?.takeIf { !it.eliminado }?.toDomain()
    }

    // Crea o actualiza según exista el id. Un reintento con el mismo id
    // modifica el mismo registro: nunca genera una copia.
    override suspend fun guardarRecordatorio(recordatorio: Recordatorio): Recordatorio {
        if (_modoSimulacion.value == ModoSimulacion.ERROR_GUARDADO) {
            throw IOException("Error simulado: no se pudo guardar el recordatorio")
        }
        val ahora = System.currentTimeMillis()
        val existente = dao.obtenerPorId(recordatorio.id)
        val entidad = recordatorio.toEntity(
            propietarioId = existente?.propietarioId ?: propietarioId,
            creadoEn = existente?.creadoEn ?: ahora,
            actualizadoEn = ahora,
            remoteId = existente?.remoteId
        )
        dao.insertar(entidad)
        sincronizador.solicitarSincronizacion()
        return entidad.toDomain()
    }

    // Borrado lógico: desaparece de la interfaz y queda pendiente de confirmarse
    // en el servicio; entonces se elimina definitivamente de Room.
    override suspend fun eliminarRecordatorio(id: String) {
        val existente = dao.obtenerPorId(id) ?: return
        dao.actualizar(
            existente.copy(
                eliminado = true,
                estadoSincronizacion = EstadoSincronizacion.PENDIENTE,
                actualizadoEn = System.currentTimeMillis(),
                ultimoError = null
            )
        )
        sincronizador.solicitarSincronizacion()
    }

    override fun cambiarModoSimulacion(modo: ModoSimulacion) {
        _modoSimulacion.value = modo
    }
}