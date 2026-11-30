package com.example.appalertagalpones.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

// api externa: open-meteo, gratis y sin api key
// licencia cc by 4.0, por eso va el crédito en la tarjeta
// no pasa por los microservicios ni se guarda en room, solo se muestra
interface OpenMeteoService {

    // get https://api.open-meteo.com/v1/forecast
    @GET("v1/forecast")
    suspend fun pronostico(
        @Query("latitude") latitud: Double,
        @Query("longitude") longitud: Double,
        @Query("current") actual: String = "temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m",
        @Query("hourly") porHora: String = "temperature_2m,relative_humidity_2m",
        @Query("timezone") zonaHoraria: String = "America/Santiago",
        @Query("forecast_days") dias: Int = 1
    ): PronosticoDto
}

data class PronosticoDto(
    val current: ClimaActualDto?,
    val hourly: ClimaPorHoraDto?
)

data class ClimaActualDto(
    // hora local, tipo "2026-11-29t15:00"
    val time: String,
    @SerializedName("temperature_2m") val temperatura: Double,
    @SerializedName("relative_humidity_2m") val humedad: Double,
    @SerializedName("weather_code") val codigoClima: Int,
    @SerializedName("wind_speed_10m") val viento: Double
)

data class ClimaPorHoraDto(
    val time: List<String>,
    @SerializedName("temperature_2m") val temperatura: List<Double>,
    @SerializedName("relative_humidity_2m") val humedad: List<Double>
)
