package com.example.apipm.data.preferences

enum class TemaApp(val etiqueta: String) {
    SISTEMA("Seguir el sistema"),
    CLARO("Claro"),
    OSCURO("Oscuro")
}

enum class OrdenLista(val etiqueta: String) {
    CREACION("Más antiguos primero"),
    TITULO("Título (A-Z)"),
    FECHA_VENCIMIENTO("Fecha de vencimiento")
}

// Modelo propio de las preferencias: no expone las claves de DataStore.
// Los valores por defecto se usan cuando falta un dato, es inválido o falla la lectura.
data class PreferenciasUsuario(
    val tema: TemaApp = TemaApp.SISTEMA,
    val mostrarCompletados: Boolean = true,
    val orden: OrdenLista = OrdenLista.CREACION
)