package com.example.apipm.ui.components

import com.example.apipm.EstadoRecordatorio
import com.example.apipm.EstadoSincronizacion

// Texto legible para cada estado
fun EstadoRecordatorio.texto(): String = when (this) {
    EstadoRecordatorio.Pendiente -> "Pendiente"
    EstadoRecordatorio.Completado -> "Completado"
    is EstadoRecordatorio.Vencido -> "Vencido ($diasDeRetraso días)"
}

// Texto legible para el estado de sincronización
fun EstadoSincronizacion.texto(): String = when (this) {
    EstadoSincronizacion.PENDIENTE -> "Pendiente de sincronizar"
    EstadoSincronizacion.SINCRONIZADO -> "Sincronizado"
    EstadoSincronizacion.ERROR -> "Error de sincronización"
}