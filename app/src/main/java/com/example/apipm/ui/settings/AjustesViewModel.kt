package com.example.apipm.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.apipm.contenedorApp
import com.example.apipm.data.preferences.OrdenLista
import com.example.apipm.data.preferences.PreferenciasRepositorio
import com.example.apipm.data.preferences.TemaApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AjustesViewModel(
    private val repositorio: PreferenciasRepositorio
) : ViewModel() {

    private val error = MutableStateFlow<String?>(null)

    val uiState: StateFlow<AjustesUiState> =
        combine(repositorio.preferencias, error) { preferencias, mensaje ->
            AjustesUiState(preferencias = preferencias, error = mensaje)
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
            initializer { AjustesViewModel(contenedorApp().preferencias) }
        }
    }
}