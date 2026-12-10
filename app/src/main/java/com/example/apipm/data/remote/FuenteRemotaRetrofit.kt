package com.example.apipm.data.remote

import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class FuenteRemotaRetrofit(
    private val api: RecordatorioApi
) : FuenteRemotaRecordatorios {

    override suspend fun obtenerTodos(): ResultadoRemoto<List<RecordatorioDto>> =
        ejecutar({ api.obtenerTodos() }) { cuerpo -> cuerpo.orEmpty() }

    override suspend fun guardar(recordatorio: RecordatorioDto): ResultadoRemoto<RecordatorioDto> =
        ejecutar({ api.guardar(recordatorio.id, recordatorio) }) { cuerpo -> cuerpo ?: recordatorio }

    // Si el servidor no conoce el recordatorio (404), el objetivo ya se cumplió.
    override suspend fun eliminar(id: String): ResultadoRemoto<Unit> =
        when (val resultado = ejecutar({ api.eliminar(id) }) { Unit }) {
            is ResultadoRemoto.SolicitudInvalida ->
                if (resultado.codigo == 404) ResultadoRemoto.Exito(Unit) else resultado
            else -> resultado
        }

    // Traduce respuestas y excepciones a un ResultadoRemoto.
    private suspend fun <T, R> ejecutar(
        llamada: suspend () -> Response<T>,
        convertir: (T?) -> R
    ): ResultadoRemoto<R> {
        return try {
            val respuesta = llamada()
            val codigo = respuesta.code()
            when {
                respuesta.isSuccessful -> ResultadoRemoto.Exito(convertir(respuesta.body()))
                codigo in 400..499 -> ResultadoRemoto.SolicitudInvalida(codigo, respuesta.message())
                codigo in 500..599 -> ResultadoRemoto.ErrorServidor(codigo, respuesta.message())
                else -> ResultadoRemoto.Desconocido("Respuesta inesperada ($codigo)")
            }
        } catch (e: SocketTimeoutException) {
            ResultadoRemoto.Timeout
        } catch (e: UnknownHostException) {
            ResultadoRemoto.SinConexion
        } catch (e: IOException) {
            ResultadoRemoto.SinConexion
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            ResultadoRemoto.Desconocido(e.message ?: "Error desconocido")
        }
    }
}