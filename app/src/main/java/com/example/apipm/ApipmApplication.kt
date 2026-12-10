package com.example.apipm

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.apipm.data.RecordatorioRepositorio
import com.example.apipm.data.RecordatorioRepositorioLocalFirst
import com.example.apipm.data.local.AppDatabase
import com.example.apipm.data.preferences.PreferenciasRepositorio
import com.example.apipm.data.preferences.dataStorePreferencias

class ApipmApplication : Application() {
    val contenedor: ContenedorApp by lazy { ContenedorApp(this) }
}

// Crea una sola vez las dependencias compartidas (base de datos, repositorios...).
class ContenedorApp(private val contexto: Context) {

    private val baseDatos: AppDatabase by lazy { AppDatabase.obtener(contexto) }

    val recordatorios: RecordatorioRepositorio by lazy {
        RecordatorioRepositorioLocalFirst(baseDatos.recordatorioDao())
    }

    val preferencias: PreferenciasRepositorio by lazy {
        PreferenciasRepositorio(contexto.dataStorePreferencias)
    }
}

// Permite que las fábricas de los ViewModel lleguen al contenedor.
fun CreationExtras.contenedorApp(): ContenedorApp =
    (this[APPLICATION_KEY] as ApipmApplication).contenedor