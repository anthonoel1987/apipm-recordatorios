package com.example.apipm.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.apipm.Recordatorio
import com.example.apipm.contenedorApp
import com.example.apipm.data.RecordatorioRepositorio
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class DetalleViewModel(
    private val id: String,
    private val repositorio: RecordatorioRepositorio
) : ViewModel() {

    private val reintentos = MutableStateFlow(0)

    // Observa el registro: si se edita, el detalle se actualiza solo.
    val uiState: StateFlow<DetalleUiState> = reintentos
        .flatMapLatest {
            repositorio.observarRecordatorio(id)
                .map<Recordatorio?, DetalleUiState> { recordatorio ->
                    if (recordatorio == null) {
                        DetalleUiState.NoEncontrado
                    } else {
                        DetalleUiState.Exito(recordatorio)
                    }
                }
                .onStart { emit(DetalleUiState.Cargando) }
                .catch { error ->
                    emit(DetalleUiState.Error(error.message ?: "No se pudo cargar el recordatorio"))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DetalleUiState.Cargando
        )

    private val _errorEliminar = MutableStateFlow<String?>(null)
    val errorEliminar: StateFlow<String?> = _errorEliminar.asStateFlow()

    // Acción de reintento.
    fun cargar() {
        reintentos.update { it + 1 }
    }

    fun eliminar(onListo: () -> Unit) {
        viewModelScope.launch {
            try {
                repositorio.eliminarRecordatorio(id)
                onListo()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _errorEliminar.value = e.message ?: "No se pudo eliminar el recordatorio"
            }
        }
    }

    companion object {
        // El id llega desde el argumento de la ruta.
        fun crearFactory(id: String): ViewModelProvider.Factory = viewModelFactory {
            initializer { DetalleViewModel(id, contenedorApp().recordatorios) }
        }
    }
}