package com.example.apipm.data.remote

import com.google.gson.Gson
import com.google.gson.JsonParseException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

data class EstadisticasServidor(val peticiones: Int = 0, val registros: Int = 0)

// Servicio remoto simulado: responde dentro de la app, antes de salir a la red.
// Guarda los recordatorios en memoria, por lo que se pueden comprobar
// duplicados. Se conecta como un interceptor de OkHttp.
class ServidorSimulado : Interceptor {

    private val gson = Gson()
    private val almacen = ConcurrentHashMap<String, RecordatorioDto>()
    private val peticiones = AtomicInteger(0)
    private val contadorRemoto = AtomicInteger(0)

    private val _modo = MutableStateFlow(ModoRed.NORMAL)
    val modo: StateFlow<ModoRed> = _modo.asStateFlow()

    private val _estadisticas = MutableStateFlow(EstadisticasServidor())
    val estadisticas: StateFlow<EstadisticasServidor> = _estadisticas.asStateFlow()

    fun cambiarModo(nuevo: ModoRed) {
        _modo.value = nuevo
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val peticion = chain.request()
        Thread.sleep(LATENCIA_MS)
        peticiones.incrementAndGet()
        try {
            return when (_modo.value) {
                ModoRed.SIN_CONEXION -> throw UnknownHostException("Sin conexión (simulada)")
                ModoRed.TIMEOUT -> throw SocketTimeoutException("Tiempo de espera agotado (simulado)")
                ModoRed.ERROR_SERVIDOR ->
                    respuesta(peticion, 500, "{\"error\":\"Error interno simulado\"}")
                ModoRed.SOLICITUD_INVALIDA ->
                    respuesta(peticion, 400, "{\"error\":\"Solicitud inválida simulada\"}")
                ModoRed.NORMAL -> atender(peticion)
            }
        } finally {
            _estadisticas.value = EstadisticasServidor(peticiones.get(), almacen.size)
        }
    }

    private fun atender(peticion: Request): Response {
        val segmentos = peticion.url.pathSegments.filter { it.isNotEmpty() }
        val posicion = segmentos.indexOf("recordatorios")
        val id = if (posicion >= 0) segmentos.getOrNull(posicion + 1) else null

        return when (peticion.method) {
            "GET" -> respuesta(peticion, 200, gson.toJson(almacen.values.toList()))
            "PUT" -> guardar(peticion, id)
            "DELETE" ->
                if (id != null && almacen.remove(id) != null) {
                    respuesta(peticion, 204, "")
                } else {
                    respuesta(peticion, 404, "{\"error\":\"No existe\"}")
                }
            else -> respuesta(peticion, 400, "{\"error\":\"Método no soportado\"}")
        }
    }

    private fun guardar(peticion: Request, id: String?): Response {
        val cuerpo = Buffer().also { peticion.body?.writeTo(it) }.readUtf8()
        val dto = try {
            gson.fromJson(cuerpo, RecordatorioDto::class.java)
        } catch (e: JsonParseException) {
            null
        }
        val titulo: String? = dto?.titulo
        if (id == null || dto == null || titulo.isNullOrBlank() || dto.id != id) {
            return respuesta(peticion, 400, "{\"error\":\"Datos inválidos\"}")
        }
        // Si ya existe se conserva su identificador remoto: no se crea otro registro.
        val remoteId = almacen[id]?.remoteId ?: "srv-${contadorRemoto.incrementAndGet()}"
        val guardado = dto.copy(remoteId = remoteId)
        almacen[id] = guardado
        return respuesta(peticion, 200, gson.toJson(guardado))
    }

    private fun respuesta(peticion: Request, codigo: Int, cuerpo: String): Response =
        Response.Builder()
            .request(peticion)
            .protocol(Protocol.HTTP_1_1)
            .code(codigo)
            .message(
                when (codigo) {
                    200 -> "OK"
                    204 -> "No Content"
                    400 -> "Bad Request"
                    404 -> "Not Found"
                    500 -> "Internal Server Error"
                    else -> "Respuesta simulada"
                }
            )
            .body(cuerpo.toResponseBody("application/json".toMediaType()))
            .build()

    private companion object {
        const val LATENCIA_MS = 700L
    }
}