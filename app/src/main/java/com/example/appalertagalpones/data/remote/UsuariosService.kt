package com.example.appalertagalpones.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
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

    // registro de trabajadores (lo hace el administrador)
    @POST("api/usuarios")
    suspend fun crear(@Body request: UsuarioRequest): UsuarioDto

    @PUT("api/usuarios/{usuario}")
    suspend fun actualizar(@Path("usuario") usuario: String, @Body request: UsuarioRequest): UsuarioDto

    @DELETE("api/usuarios/{usuario}")
    suspend fun eliminar(@Path("usuario") usuario: String): Response<Unit>

    @PUT("api/usuarios/{usuario}/perfil")
    suspend fun actualizarPerfil(@Path("usuario") usuario: String, @Body request: PerfilRequest): UsuarioDto

    @PUT("api/usuarios/{usuario}/clave")
    suspend fun cambiarClave(@Path("usuario") usuario: String, @Body request: CambioClaveRequest): Response<Unit>

    // recuperación de contraseña: pedir código y usarlo
    @POST("api/usuarios/recuperacion/solicitar")
    suspend fun solicitarRecuperacion(@Body request: SolicitudRecuperacionRequest): SolicitudRecuperacionResponse

    @POST("api/usuarios/recuperacion/restablecer")
    suspend fun restablecerClave(@Body request: RestablecerClaveRequest): Response<Unit>
}
