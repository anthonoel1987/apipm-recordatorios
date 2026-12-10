package com.example.apipm.ui.create

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.apipm.Categoria
import com.example.apipm.DatosSimulados
import com.example.apipm.EstadoRecordatorio
import com.example.apipm.Prioridad
import com.example.apipm.Recordatorio
import com.example.apipm.contenedorApp
import com.example.apipm.data.RecordatorioRepositorio
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.UUID

class CrearViewModel(
    private val repositorio: RecordatorioRepositorio,
    // Si viene un id, el formulario trabaja en modo edición.
    private val idEdicion: String? = null,
    // Opciones definidas: la categoría elegida debe pertenecer a este conjunto.
    private val categoriasDisponibles: Set<Categoria> = DatosSimulados.categorias
) : ViewModel() {

    // Identificador estable: se genera una sola vez, así un reintento
    // modifica el mismo registro en lugar de crear una copia.
    private val idRecordatorio: String = idEdicion ?: UUID.randomUUID().toString()

    // Recordatorio original (solo en modo edición); conserva los campos que el formulario no edita.
    private var original: Recordatorio? = null

    private val _uiState = MutableStateFlow(
        CrearUiState(
            opcionesCategoria = categoriasDisponibles.toList(),
            opcionesPrioridad = listOf(Prioridad.Baja, Prioridad.Media, Prioridad.Alta),
            esEdicion = idEdicion != null,
            cargandoInicial = idEdicion != null
        )
    )
    val uiState: StateFlow<CrearUiState> = _uiState.asStateFlow()

    init {
        if (idEdicion != null) cargarOriginal(idEdicion)
    }

    private fun cargarOriginal(id: String) {
        viewModelScope.launch {
            try {
                val encontrado = repositorio.obtenerRecordatorio(id)
                if (encontrado == null) {
                    _uiState.update { it.copy(cargandoInicial = false, noEncontrado = true) }
                } else {
                    original = encontrado
                    _uiState.update {
                        it.copy(
                            titulo = encontrado.titulo,
                            descripcion = encontrado.descripcion.orEmpty(),
                            categoria = encontrado.categoria,
                            prioridad = encontrado.prioridad,
                            fechaVencimiento = encontrado.fechaVencimiento?.toString().orEmpty(),
                            completado = encontrado.estado is EstadoRecordatorio.Completado,
                            cargandoInicial = false
                        ).validado()
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _uiState.update {
                    it.copy(
                        cargandoInicial = false,
                        errorGuardado = e.message ?: "No se pudo cargar el recordatorio"
                    )
                }
            }
        }
    }

    // Eventos que envía la interfaz

    fun onTituloChange(valor: String) {
        _uiState.update {
            it.copy(titulo = valor, validacionVisible = true, errorGuardado = null).validado()
        }
    }

    fun onDescripcionChange(valor: String) {
        _uiState.update {
            it.copy(descripcion = valor, validacionVisible = true, errorGuardado = null).validado()
        }
    }

    fun onCategoriaSeleccionada(categoria: Categoria) {
        _uiState.update {
            it.copy(categoria = categoria, validacionVisible = true, errorGuardado = null).validado()
        }
    }

    fun onPrioridadSeleccionada(prioridad: Prioridad) {
        _uiState.update {
            it.copy(prioridad = prioridad, validacionVisible = true, errorGuardado = null).validado()
        }
    }

    fun onFechaChange(valor: String) {
        _uiState.update {
            it.copy(fechaVencimiento = valor, validacionVisible = true, errorGuardado = null).validado()
        }
    }

    fun onCompletadoChange(valor: Boolean) {
        _uiState.update { it.copy(completado = valor, errorGuardado = null) }
    }

    // Guarda el recordatorio (crea o modifica). También se usa como acción de reintento.
    fun guardar() {
        val actual = _uiState.value
        if (!actual.puedeGuardar) return
        val categoria = actual.categoria ?: return
        val prioridad = actual.prioridad ?: return
        val estado: EstadoRecordatorio =
            if (actual.completado) EstadoRecordatorio.Completado else EstadoRecordatorio.Pendiente
        val fecha = parsearFecha(actual.fechaVencimiento)

        _uiState.update { it.copy(enviando = true, errorGuardado = null) }

        viewModelScope.launch {
            try {
                val base = original
                val titulo = actual.titulo.trim()
                val descripcion = actual.descripcion.trim().ifBlank { null }
                // El formulario ya está validado, por eso el require del modelo no falla.
                val recordatorio = if (base != null) {
                    base.copy(
                        titulo = titulo,
                        descripcion = descripcion,
                        categoria = categoria,
                        prioridad = prioridad,
                        estado = estado,
                        fechaVencimiento = fecha
                    )
                } else {
                    Recordatorio(
                        id = idRecordatorio,
                        titulo = titulo,
                        descripcion = descripcion,
                        categoria = categoria,
                        prioridad = prioridad,
                        estado = estado,
                        fechaVencimiento = fecha
                    )
                }
                repositorio.guardarRecordatorio(recordatorio)
                _uiState.update { it.copy(enviando = false, guardadoExitoso = true) }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _uiState.update {
                    it.copy(
                        enviando = false,
                        errorGuardado = e.message ?: "No se pudo guardar el recordatorio"
                    )
                }
            }
        }
    }

    // Reglas de validación

    private fun parsearFecha(texto: String): LocalDate? =
        if (texto.isBlank()) {
            null
        } else {
            try {
                LocalDate.parse(texto.trim())
            } catch (e: DateTimeParseException) {
                null
            }
        }

    private fun CrearUiState.validado(): CrearUiState {
        val todos = validar(this)
        return copy(
            errores = if (validacionVisible) todos else emptyMap(),
            formularioValido = todos.isEmpty()
        )
    }

    private fun validar(estado: CrearUiState): Map<CampoFormulario, String> {
        val errores = mutableMapOf<CampoFormulario, String>()

        if (estado.titulo.trim().length < TITULO_MINIMO) {
            errores[CampoFormulario.TITULO] =
                "El título debe tener al menos $TITULO_MINIMO caracteres."
        }

        if (estado.descripcion.length > DESCRIPCION_MAXIMA) {
            errores[CampoFormulario.DESCRIPCION] =
                "La descripción no puede superar los $DESCRIPCION_MAXIMA caracteres " +
                        "(tiene ${estado.descripcion.length})."
        }

        if (estado.fechaVencimiento.isNotBlank() && parsearFecha(estado.fechaVencimiento) == null) {
            errores[CampoFormulario.FECHA] = "Usa el formato AAAA-MM-DD (por ejemplo 2026-12-31)."
        }

        val categoria = estado.categoria
        if (categoria == null || categoria !in categoriasDisponibles) {
            errores[CampoFormulario.CATEGORIA] = "Selecciona una categoría de la lista."
        }

        if (estado.prioridad == null) {
            errores[CampoFormulario.PRIORIDAD] = "Selecciona una prioridad."
        }

        return errores
    }

    companion object {
        const val TITULO_MINIMO = 4
        const val DESCRIPCION_MAXIMA = 200

        fun crearFactory(idEdicion: String?): ViewModelProvider.Factory = viewModelFactory {
            initializer { CrearViewModel(contenedorApp().recordatorios, idEdicion) }
        }
    }
}