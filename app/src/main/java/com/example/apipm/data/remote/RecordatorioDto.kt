package com.example.apipm.data.remote

// Modelo remoto: así viajan los datos por la red (los nombres coinciden con el JSON).
data class RecordatorioDto(
    val id: String,
    val remoteId: String? = null,
    val titulo: String,
    val descripcion: String? = null,
    val categoriaId: Int,
    val categoriaNombre: String,
    val prioridad: String,
    val completado: Boolean,
    val ubicacion: String? = null,
    val fechaVencimiento: String? = null,
    val actualizadoEn: Long
)