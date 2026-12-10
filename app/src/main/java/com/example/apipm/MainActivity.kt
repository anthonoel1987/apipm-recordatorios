package com.example.apipm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.apipm.data.preferences.PreferenciasUsuario
import com.example.apipm.data.preferences.TemaApp
import com.example.apipm.navigation.AppNavHost
import com.example.apipm.ui.theme.ApipmTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferenciasRepositorio = (application as ApipmApplication).contenedor.preferencias
        setContent {
            val preferencias by preferenciasRepositorio.preferencias
                .collectAsStateWithLifecycle(initialValue = PreferenciasUsuario())
            val sistemaOscuro = isSystemInDarkTheme()
            val oscuro = when (preferencias.tema) {
                TemaApp.SISTEMA -> sistemaOscuro
                TemaApp.CLARO -> false
                TemaApp.OSCURO -> true
            }
            ApipmTheme(darkTheme = oscuro) {
                AppNavHost()
            }
        }
    }
}