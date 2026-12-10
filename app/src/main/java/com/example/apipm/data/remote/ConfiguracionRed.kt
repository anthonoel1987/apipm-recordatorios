package com.example.apipm.data.remote

import com.example.apipm.BuildConfig
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ConfiguracionRed {

    // La URL base y la clave vienen de BuildConfig (se leen de local.properties).
    fun crearApi(servidorSimulado: ServidorSimulado?): RecordatorioApi {
        val cliente = OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .addInterceptor(interceptorDeClave())
            .apply {
                if (BuildConfig.DEBUG) {
                    addInterceptor(
                        HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
                    )
                }
                // Va al final: responde antes de salir a la red.
                if (servidorSimulado != null) addInterceptor(servidorSimulado)
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(RecordatorioApi::class.java)
    }

    // Agrega la clave solo si está configurada; nunca está escrita en el código.
    private fun interceptorDeClave() = Interceptor { cadena ->
        val peticion = cadena.request()
        val nueva = if (BuildConfig.API_KEY.isNotBlank()) {
            peticion.newBuilder().header("X-Api-Key", BuildConfig.API_KEY).build()
        } else {
            peticion
        }
        cadena.proceed(nueva)
    }
}