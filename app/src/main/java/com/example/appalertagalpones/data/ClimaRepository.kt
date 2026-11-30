package com.example.appalertagalpones.data

import com.example.appalertagalpones.data.model.ClimaExterior
import com.example.appalertagalpones.data.model.InterpretadorClima
import com.example.appalertagalpones.data.remote.ApiConfig
import com.example.appalertagalpones.data.remote.ErrorServidor
import com.example.appalertagalpones.data.remote.OpenMeteoService
import com.example.appalertagalpones.data.remote.llamadaSegura
import java.io.IOException

// clima desde open-meteo, ojo: no guarda nada en room ni en los microservicios
class ClimaRepository(private val service: OpenMeteoService) {

    suspend fun climaActual(
        latitud: Double = ApiConfig.LATITUD_FUNDOS,
        longitud: Double = ApiConfig.LONGITUD_FUNDOS
    ): Result<ClimaExterior> {
        val resultado = llamadaSegura { InterpretadorClima.desde(service.pronostico(latitud, longitud)) }
        val error = resultado.exceptionOrNull()
        return when {
            // cambiar el mensaje porque llamadaSegura habla de microservicios y esto es la api externa
            error?.cause is IOException ->
                Result.failure(ErrorServidor("No se pudo obtener el clima exterior. Revisa la conexión a internet.", null, error))
            error != null -> Result.failure(error)
            else -> resultado.getOrNull()?.let { Result.success(it) }
                ?: Result.failure(ErrorServidor("Open-Meteo respondió sin datos de clima"))
        }
    }
}
