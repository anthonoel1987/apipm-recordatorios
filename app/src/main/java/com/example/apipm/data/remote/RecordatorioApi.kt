package com.example.apipm.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path

interface RecordatorioApi {

    @GET("recordatorios")
    suspend fun obtenerTodos(): Response<List<RecordatorioDto>>

    // PUT con el id del cliente: crear o actualizar es la misma operación
    // y repetirla nunca genera duplicados.
    @PUT("recordatorios/{id}")
    suspend fun guardar(
        @Path("id") id: String,
        @Body cuerpo: RecordatorioDto
    ): Response<RecordatorioDto>

    @DELETE("recordatorios/{id}")
    suspend fun eliminar(@Path("id") id: String): Response<Unit>
}