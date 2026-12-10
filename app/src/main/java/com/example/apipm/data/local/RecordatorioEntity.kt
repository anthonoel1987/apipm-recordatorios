package com.example.apipm.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.apipm.EstadoSincronizacion

// Mientras no exista autenticación, todos los datos pertenecen a este propietario.
const val PROPIETARIO_LOCAL = "local"

@Entity(tableName = "recordatorios")
data class RecordatorioEntity(
    @PrimaryKey val id: String,              // UUID: identificador estable
    val propietarioId: String,
    val titulo: String,
    val descripcion: String?,
    val categoriaId: Int,
    val categoriaNombre: String,
    val prioridad: String,
    val completado: Boolean,
    val ubicacion: String?,
    val fechaVencimiento: String?,           // formato AAAA-MM-DD
    val creadoEn: Long,
    val actualizadoEn: Long,
    val estadoSincronizacion: EstadoSincronizacion,
    val eliminado: Boolean,                  // borrado lógico hasta sincronizar
    val remoteId: String?,
    val ultimoError: String?
)