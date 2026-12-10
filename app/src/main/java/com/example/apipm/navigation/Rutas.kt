package com.example.apipm.navigation

// Rutas de la aplicación y su argumento.
object Rutas {
    const val LISTA = "lista"
    const val CREAR = "crear"
    const val AJUSTES = "ajustes"

    // Argumento de las rutas de detalle y edición: el id del recordatorio (texto UUID).
    const val ARG_ID = "id"
    const val DETALLE = "detalle/{$ARG_ID}"
    const val EDITAR = "editar/{$ARG_ID}"

    fun detalle(id: String): String = "detalle/$id"
    fun editar(id: String): String = "editar/$id"
}