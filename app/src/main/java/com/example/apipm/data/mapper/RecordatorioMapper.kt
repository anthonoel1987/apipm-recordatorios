package com.example.apipm.data.mapper

import com.example.apipm.Categoria
import com.example.apipm.EstadoRecordatorio
import com.example.apipm.EstadoSincronizacion
import com.example.apipm.Prioridad
import com.example.apipm.Recordatorio
import com.example.apipm.data.local.RecordatorioEntity
import java.time.LocalDate
import java.time.temporal.ChronoUnit

// Entidad (Room) -> dominio. "Vencido" no se guarda: se calcula con la fecha.
fun RecordatorioEntity.toDomain(hoy: LocalDate = LocalDate.now()): Recordatorio {
    val fecha = fechaVencimiento?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val estado: EstadoRecordatorio = when {
        completado -> EstadoRecordatorio.Completado
        fecha != null && fecha.isBefore(hoy) ->
            EstadoRecordatorio.Vencido(ChronoUnit.DAYS.between(fecha, hoy).toInt())
        else -> EstadoRecordatorio.Pendiente
    }
    return Recordatorio(
        id = id,
        titulo = titulo,
        descripcion = descripcion,
        categoria = Categoria(categoriaId, categoriaNombre),
        prioridad = prioridadDesdeTexto(prioridad),
        estado = estado,
        ubicacion = ubicacion,
        fechaVencimiento = fecha,
        estadoSincronizacion = estadoSincronizacion
    )
}

// Dominio -> entidad. Todo cambio local queda como PENDIENTE de sincronizar.
fun Recordatorio.toEntity(
    propietarioId: String,
    creadoEn: Long,
    actualizadoEn: Long,
    remoteId: String?
): RecordatorioEntity = RecordatorioEntity(
    id = id,
    propietarioId = propietarioId,
    titulo = titulo,
    descripcion = descripcion,
    categoriaId = categoria.id,
    categoriaNombre = categoria.nombre,
    prioridad = prioridad.nombre,
    completado = estado is EstadoRecordatorio.Completado,
    ubicacion = ubicacion,
    fechaVencimiento = fechaVencimiento?.toString(),
    creadoEn = creadoEn,
    actualizadoEn = actualizadoEn,
    estadoSincronizacion = EstadoSincronizacion.PENDIENTE,
    eliminado = false,
    remoteId = remoteId,
    ultimoError = null
)

private fun prioridadDesdeTexto(texto: String): Prioridad = when (texto) {
    "Alta" -> Prioridad.Alta
    "Media" -> Prioridad.Media
    else -> Prioridad.Baja
}