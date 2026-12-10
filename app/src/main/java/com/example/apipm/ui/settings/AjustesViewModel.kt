package com.example.apipm.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.apipm.contenedorApp
import com.example.apipm.data.RecordatorioRepositorio
import com.example.apipm.data.preferences.OrdenLista
import com.example.apipm.data.preferences.PreferenciasRepositorio
import com.example.apipm.data.preferences.TemaApp
import com.example.apipm.data.remote.EstadisticasServidor
import com.example.apipm.data.remote.ModoRed
import com.example.apipm.data.remote.ServidorSimulado
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AjustesViewModel(
    private val repositorio: PreferenciasRepositorio,
    private val recordatorios: RecordatorioRepositorio,
    private val servidor: ServidorSimulado?
) : ViewModel() {

    private val error = MutableStateFlow<String?>(null)

    private val flujoModo: Flow<ModoRed?> = servidor?.modo ?: flowOf(null)
    private val flujoEstadisticas: Flow<EstadisticasServidor> =
        servidor?.estadisticas ?: flowOf(EstadisticasServidor())

    private val estadoRed: Flow<EstadoRed> = combine(
        flujoModo,
        flujoEstadisticas,
        recordatorios.sincronizando,
        recordatorios.observarPendientes(),
        recordatorios.mensajeSincronizacion
    ) { modo, estadisticas, sincronizando, pendientes, mensaje ->
        EstadoRed(
            modoRed = modo,
            estadisticas = estadisticas,
            sincronizando = sincronizando,
            pendientes = pendientes,
            mensaje = mensaje
        )
    }

    val uiState: StateFlow<AjustesUiState> =
        combine(repositorio.preferencias, error, estadoRed) { preferencias, mensaje, red ->
            AjustesUiState(preferencias = preferencias, error = mensaje, red = red)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AjustesUiState()
        )

    fun onTemaChange(tema: TemaApp) = guardar { repositorio.guardarTema(tema) }

    fun onMostrarCompletadosChange(mostrar: Boolean) =
        guardar { repositorio.guardarMostrarCompletados(mostrar) }

    fun onOrdenChange(orden: OrdenLista) = guardar { repositorio.guardarOrden(orden) }

    fun restablecer() = guardar { repositorio.restablecer() }

    // Cambia el comportamiento del servicio simulado. Al volver a "normal"
    // se intenta sincronizar, como si el servicio se hubiera recuperado.
    fun onModoRedChange(modo: ModoRed) {
        servidor?.cambiarModo(modo)
        if (modo == ModoRed.NORMAL) recordatorios.sincronizarAhora()
    }

    fun sincronizarAhora() {
        recordatorios.sincronizarAhora()
    }

    private fun guardar(accion: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                accion()
                error.value = null
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                error.value = "No se pudo guardar la preferencia. Inténtalo de nuevo."
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val contenedor = contenedorApp()
                AjustesViewModel(
                    contenedor.preferencias,
                    contenedor.recordatorios,
                    contenedor.servidorSimulado
                )
            }
        }
    }
}