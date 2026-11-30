package com.example.appalertagalpones.data.remote

import com.example.appalertagalpones.data.model.AccionRegistrada
import com.example.appalertagalpones.data.model.Alerta
import com.example.appalertagalpones.data.model.Medicion
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

// endpoints de ms-monitoreo (puerto 8082)
interface MonitoreoService {

    // galpones (crud)
    @GET("api/galpones")
    suspend fun galpones(): List<GalponDto>

    @POST("api/galpones")
    suspend fun crearGalpon(@Body galpon: GalponRequest): GalponDto

    @PUT("api/galpones/{id}")
    suspend fun actualizarGalpon(@Path("id") id: Int, @Body galpon: GalponRequest): GalponDto

    @DELETE("api/galpones/{id}")
    suspend fun eliminarGalpon(@Path("id") id: Int): Response<Unit>

    // lecturas y simulador
    @GET("api/galpones/lecturas")
    suspend fun lecturas(): List<LecturaDto>

    @POST("api/galpones/{id}/simular")
    suspend fun simular(@Path("id") id: Int, @Body request: SimulacionRequest): GalponDto

    @DELETE("api/galpones/{id}/simular")
    suspend fun restablecer(@Path("id") id: Int): GalponDto

    // mediciones
    @POST("api/mediciones")
    suspend fun registrarMedicion(@Body medicion: Medicion): Medicion

    // alertas
    @GET("api/alertas")
    suspend fun alertas(): List<Alerta>

    @POST("api/alertas")
    suspend fun crearAlerta(@Body alerta: Alerta): Alerta

    @PUT("api/alertas/{id}/atencion")
    suspend fun cambiarAtencion(@Path("id") id: Long, @Body request: AtencionRequest): Alerta

    // acciones
    @GET("api/acciones")
    suspend fun acciones(): List<AccionRegistrada>

    @POST("api/acciones")
    suspend fun registrarAccion(@Body accion: AccionRegistrada): AccionRegistrada
}
