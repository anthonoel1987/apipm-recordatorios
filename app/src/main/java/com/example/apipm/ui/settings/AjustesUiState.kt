package com.example.apipm.ui.settings

import com.example.apipm.data.preferences.PreferenciasUsuario
import com.example.apipm.data.remote.EstadisticasServidor
import com.example.apipm.data.remote.ModoRed

// Estado de la sincronización y del servicio simulado.
data class EstadoRed(
    val modoRed: ModoRed? = null,   // null si no se usa el servicio simulado
    val estadisticas: EstadisticasServidor = EstadisticasServidor(),
    val sincronizando: Boolean = false,
    val pendientes: Int = 0,
    val mensaje: String? = null
)

data class AjustesUiState(
    val preferencias: PreferenciasUsuario = PreferenciasUsuario(),
    val error: String? = null,
    val red: EstadoRed = EstadoRed()
)