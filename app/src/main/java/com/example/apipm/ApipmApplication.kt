package com.example.apipm

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.apipm.data.RecordatorioRepositorio
import com.example.apipm.data.RecordatorioRepositorioLocalFirst
import com.example.apipm.data.local.AppDatabase
import com.example.apipm.data.local.PROPIETARIO_LOCAL
import com.example.apipm.data.preferences.PreferenciasRepositorio
import com.example.apipm.data.preferences.dataStorePreferencias
import com.example.apipm.data.remote.ConfiguracionRed
import com.example.apipm.data.remote.FuenteRemotaRecordatorios
import com.example.apipm.data.remote.FuenteRemotaRetrofit
import com.example.apipm.data.remote.ServidorSimulado
import com.example.apipm.data.sync.ObservadorConectividad
import com.example.apipm.data.sync.SincronizadorRecordatorios
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class ApipmApplication : Application() {
    val contenedor: ContenedorApp by lazy { ContenedorApp(this) }
}

// Crea una sola vez las dependencias compartidas (base de datos, red, repositorios...).
class ContenedorApp(private val contexto: Context) {

    // Alcance de segundo plano que vive mientras viva la aplicación.
    private val alcanceApp = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val baseDatos: AppDatabase by lazy { AppDatabase.obtener(contexto) }

    // Servicio simulado: solo existe si la configuración lo indica (api.simulado=true).
    val servidorSimulado: ServidorSimulado? by lazy {
        if (BuildConfig.USAR_SERVIDOR_SIMULADO) ServidorSimulado() else null
    }

    private val fuenteRemota: FuenteRemotaRecordatorios by lazy {
        FuenteRemotaRetrofit(ConfiguracionRed.crearApi(servidorSimulado))
    }

    private val conectividad: ObservadorConectividad by lazy { ObservadorConectividad(contexto) }

    val recordatorios: RecordatorioRepositorio by lazy {
        val dao = baseDatos.recordatorioDao()
        val sincronizador = SincronizadorRecordatorios(
            dao = dao,
            remota = fuenteRemota,
            conectividad = conectividad,
            propietarioId = PROPIETARIO_LOCAL,
            alcance = alcanceApp
        )
        RecordatorioRepositorioLocalFirst(dao, sincronizador)
    }

    val preferencias: PreferenciasRepositorio by lazy {
        PreferenciasRepositorio(contexto.dataStorePreferencias)
    }
}

// Permite que las fábricas de los ViewModel lleguen al contenedor.
fun CreationExtras.contenedorApp(): ContenedorApp =
    (this[APPLICATION_KEY] as ApipmApplication).contenedor