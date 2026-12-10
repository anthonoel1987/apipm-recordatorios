package com.example.apipm.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

// Una sola instancia de DataStore para toda la aplicación.
val Context.dataStorePreferencias: DataStore<Preferences> by preferencesDataStore(
    name = "preferencias_usuario"
)

class PreferenciasRepositorio(private val dataStore: DataStore<Preferences>) {

    // Claves tipadas
    private object Claves {
        val TEMA = stringPreferencesKey("tema")
        val MOSTRAR_COMPLETADOS = booleanPreferencesKey("mostrar_completados")
        val ORDEN = stringPreferencesKey("orden")
    }

    val preferencias: Flow<PreferenciasUsuario> = dataStore.data
        .catch { error ->
            // Si falla la lectura, se usan los valores predeterminados.
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            PreferenciasUsuario(
                tema = leerEnum(prefs[Claves.TEMA], TemaApp.SISTEMA),
                mostrarCompletados = prefs[Claves.MOSTRAR_COMPLETADOS] ?: true,
                orden = leerEnum(prefs[Claves.ORDEN], OrdenLista.CREACION)
            )
        }

    suspend fun guardarTema(tema: TemaApp) {
        dataStore.edit { it[Claves.TEMA] = tema.name }
    }

    suspend fun guardarMostrarCompletados(mostrar: Boolean) {
        dataStore.edit { it[Claves.MOSTRAR_COMPLETADOS] = mostrar }
    }

    suspend fun guardarOrden(orden: OrdenLista) {
        dataStore.edit { it[Claves.ORDEN] = orden.name }
    }

    suspend fun restablecer() {
        dataStore.edit { it.clear() }
    }
}

// Si el texto guardado no corresponde a ninguna opción, devuelve el valor predeterminado.
private inline fun <reified T : Enum<T>> leerEnum(valor: String?, predeterminado: T): T =
    enumValues<T>().firstOrNull { it.name == valor } ?: predeterminado