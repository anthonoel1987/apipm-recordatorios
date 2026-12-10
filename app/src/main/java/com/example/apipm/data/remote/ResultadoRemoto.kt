package com.example.apipm.data.remote

// Resultado de una llamada remota. Distingue cada situación en la capa de datos.
sealed interface ResultadoRemoto<out T> {
    data class Exito<T>(val datos: T) : ResultadoRemoto<T>
    data class ErrorServidor(val codigo: Int, val mensaje: String) : ResultadoRemoto<Nothing>
    data class SolicitudInvalida(val codigo: Int, val mensaje: String) : ResultadoRemoto<Nothing>
    data object Timeout : ResultadoRemoto<Nothing>
    data object SinConexion : ResultadoRemoto<Nothing>
    data class Desconocido(val mensaje: String) : ResultadoRemoto<Nothing>
}

// Texto corto para mostrar o guardar como último error.
fun ResultadoRemoto<*>.descripcionError(): String? = when (this) {
    is ResultadoRemoto.Exito -> null
    is ResultadoRemoto.ErrorServidor -> "Error del servidor ($codigo)"
    is ResultadoRemoto.SolicitudInvalida -> "Solicitud inválida ($codigo)"
    ResultadoRemoto.Timeout -> "Tiempo de espera agotado"
    ResultadoRemoto.SinConexion -> "Sin conexión"
    is ResultadoRemoto.Desconocido -> mensaje
}