package com.example.apipm.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.apipm.EstadoRecordatorio
import com.example.apipm.Recordatorio
import com.example.apipm.contenedorApp
import com.example.apipm.data.ModoSimulacion
import com.example.apipm.data.RecordatorioRepositorio
import com.example.apipm.data.preferences.OrdenLista
import com.example.apipm.data.preferences.PreferenciasRepositorio
import com.example.apipm.data.preferences.PreferenciasUsuario
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

@OptIn(ExperimentalCoroutinesApi::class)
class ListaViewModel(
    private val repositorio: RecordatorioRepositorio,
    private val preferencias: PreferenciasRepositorio
) : ViewModel() {

    private val filtroSeleccionado = MutableStateFlow(Filtro.TODOS)

    // Cada vez que cambia este contador se vuelve a cargar la lista (reintento).
    private val reintentos = MutableStateFlow(0)

    val uiState: StateFlow<ListaUiState> = reintentos
        .flatMapLatest {
            combine(
                repositorio.observarRecordatorios(),
                filtroSeleccionado,
                preferencias.preferencias
            ) { lista, filtro, prefs -> construirEstado(lista, filtro, prefs) }
                .onStart { emit(ListaUiState.Cargando) }
                .catch { error ->
                    emit(ListaUiState.Error(error.message ?: "Ocurrió un error inesperado"))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ListaUiState.Cargando
        )

    val modoSimulacion: StateFlow<ModoSimulacion> = repositorio.modoSimulacion

    private fun construirEstado(
        lista: List<Recordatorio>,
        filtro: Filtro,
        prefs: PreferenciasUsuario
    ): ListaUiState {
        if (lista.isEmpty()) return ListaUiState.Vacio

        // Preferencia: mostrar u ocultar los completados.
        val visibles = if (prefs.mostrarCompletados) {
            lista
        } else {
            lista.filter { it.estado !is EstadoRecordatorio.Completado }
        }

        // Preferencia: orden de la lista.
        val ordenados = when (prefs.orden) {
            OrdenLista.CREACION -> visibles
            OrdenLista.TITULO -> visibles.sortedBy { it.titulo.lowercase() }
            OrdenLista.FECHA_VENCIMIENTO ->
                visibles.sortedBy { it.fechaVencimiento?.toEpochDay() ?: Long.MAX_VALUE }
        }

        return ListaUiState.Contenido(filtro = filtro, recordatorios = filtro.aplicar(ordenados))
    }

    fun seleccionarFiltro(filtro: Filtro) {
        filtroSeleccionado.value = filtro
    }

    fun reintentar() {
        reintentos.update { it + 1 }
    }

    // Cambia el modo de simulación y recarga para ver el resultado de inmediato.
    fun cambiarModoSimulacion(modo: ModoSimulacion) {
        repositorio.cambiarModoSimulacion(modo)
        reintentar()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val contenedor = contenedorApp()
                ListaViewModel(contenedor.recordatorios, contenedor.preferencias)
            }
        }
    }
}