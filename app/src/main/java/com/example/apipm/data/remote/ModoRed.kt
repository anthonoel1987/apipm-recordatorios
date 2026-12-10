package com.example.apipm.data.remote

// Modos del servicio simulado, para probar cada tipo de resultado.
enum class ModoRed(val etiqueta: String) {
    NORMAL("Servicio normal"),
    SIN_CONEXION("Sin conexión"),
    TIMEOUT("Tiempo de espera agotado"),
    ERROR_SERVIDOR("Error del servidor (500)"),
    SOLICITUD_INVALIDA("Solicitud inválida (400)")
}