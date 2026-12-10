package com.example.apipm.data.mapper

import com.example.apipm.EstadoSincronizacion
import com.example.apipm.data.local.RecordatorioEntity
import com.example.apipm.data.remote.RecordatorioDto

// Entidad (Room) -> DTO que se envía al servicio.
fun RecordatorioEntity.toDto(): RecordatorioDto = RecordatorioDto(
    id = id,
    remoteId = remoteId,
    titulo = titulo,
    descripcion = descripcion,
    categoriaId = categoriaId,
    categoriaNombre = categoriaNombre,
    prioridad = prioridad,
    completado = completado,
    ubicacion = ubicacion,
    fechaVencimiento = fechaVencimiento,
    actualizadoEn = actualizadoEn
)

// DTO recibido -> entidad ya sincronizada.
fun RecordatorioDto.toEntity(propietarioId: String, creadoEn: Long): RecordatorioEntity =
    RecordatorioEntity(
        id = id,
        propietarioId = propietarioId,
        titulo = titulo,
        descripcion = descripcion,
        categoriaId = categoriaId,
        categoriaNombre = categoriaNombre,
        prioridad = prioridad,
        completado = completado,
        ubicacion = ubicacion,
        fechaVencimiento = fechaVencimiento,
        creadoEn = creadoEn,
        actualizadoEn = actualizadoEn,
        estadoSincronizacion = EstadoSincronizacion.SINCRONIZADO,
        eliminado = false,
        remoteId = remoteId,
        ultimoError = null
    )