package com.example.apipm.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.apipm.data.preferences.OrdenLista
import com.example.apipm.data.preferences.TemaApp
import com.example.apipm.data.remote.ModoRed
import com.example.apipm.ui.components.SelectorOpciones

// Versión con estado: obtiene el ViewModel y observa su UiState.
@Composable
fun AjustesScreen(
    onVolver: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AjustesViewModel = viewModel(factory = AjustesViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AjustesContenido(
        uiState = uiState,
        onTemaChange = viewModel::onTemaChange,
        onMostrarCompletadosChange = viewModel::onMostrarCompletadosChange,
        onOrdenChange = viewModel::onOrdenChange,
        onRestablecer = viewModel::restablecer,
        onModoRedChange = viewModel::onModoRedChange,
        onSincronizarAhora = viewModel::sincronizarAhora,
        onVolver = onVolver,
        modifier = modifier
    )
}

// Versión sin estado: solo dibuja el UiState.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AjustesContenido(
    uiState: AjustesUiState,
    onTemaChange: (TemaApp) -> Unit,
    onMostrarCompletadosChange: (Boolean) -> Unit,
    onOrdenChange: (OrdenLista) -> Unit,
    onRestablecer: () -> Unit,
    onModoRedChange: (ModoRed) -> Unit,
    onSincronizarAhora: () -> Unit,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier
) {
    val red = uiState.red

    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Ajustes") },
                navigationIcon = {
                    TextButton(onClick = onVolver) { Text("← Volver") }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Preferencias (DataStore)
            SelectorOpciones(
                titulo = "Tema",
                opciones = TemaApp.entries,
                seleccion = uiState.preferencias.tema,
                etiqueta = { it.etiqueta },
                onSeleccionar = onTemaChange
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Mostrar recordatorios completados")
                Switch(
                    checked = uiState.preferencias.mostrarCompletados,
                    onCheckedChange = onMostrarCompletadosChange
                )
            }

            SelectorOpciones(
                titulo = "Orden de la lista",
                opciones = OrdenLista.entries,
                seleccion = uiState.preferencias.orden,
                etiqueta = { it.etiqueta },
                onSeleccionar = onOrdenChange
            )

            uiState.error?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            OutlinedButton(
                onClick = onRestablecer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Restablecer preferencias")
            }

            HorizontalDivider()

            // Sincronización
            Text(
                text = "Sincronización",
                style = MaterialTheme.typography.titleMedium
            )
            Text("Cambios pendientes: ${red.pendientes}")
            if (red.sincronizando) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    Text("Sincronizando...")
                }
            }
            red.mensaje?.let {
                Text(text = it, style = MaterialTheme.typography.bodyMedium)
            }
            Button(
                onClick = onSincronizarAhora,
                enabled = !red.sincronizando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Sincronizar ahora")
            }

            // Pruebas de red (solo si se usa el servicio simulado)
            red.modoRed?.let { modo ->
                HorizontalDivider()
                Text(
                    text = "Pruebas de red (servicio simulado)",
                    style = MaterialTheme.typography.titleMedium
                )
                SelectorOpciones(
                    titulo = "Comportamiento del servicio",
                    opciones = ModoRed.entries,
                    seleccion = modo,
                    etiqueta = { it.etiqueta },
                    onSeleccionar = onModoRedChange
                )
                Text(
                    text = "Peticiones recibidas: ${red.estadisticas.peticiones} · " +
                            "Registros en el servidor: ${red.estadisticas.registros}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}