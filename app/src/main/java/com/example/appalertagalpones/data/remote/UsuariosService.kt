package com.example.appalertagalpones.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

// endpoints de ms-usuarios (puerto 8081)
interface UsuariosService {

    @POST("api/usuarios/login")
    suspend fun login(@Body request: LoginRequest): UsuarioDto

    @GET("api/usuarios")
    suspend fun listar(@Query("rol") rol: String? = null): List<UsuarioDto>

    @GET("api/usuarios/{usuario}")
    suspend fun buscar(@Path("usuario") usuario: String): UsuarioDto
}
