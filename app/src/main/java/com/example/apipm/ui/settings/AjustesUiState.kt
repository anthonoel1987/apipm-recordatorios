package com.example.apipm.ui.settings

import com.example.apipm.data.preferences.PreferenciasUsuario

data class AjustesUiState(
    val preferencias: PreferenciasUsuario = PreferenciasUsuario(),
    val error: String? = null
)