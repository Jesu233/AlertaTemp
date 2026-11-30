package com.example.appalertagalpones.data.model

import com.example.appalertagalpones.data.remote.PronosticoDto

// clima afuera de los fundos (open-meteo)
data class ClimaExterior(
    val temperatura: Double,
    val humedad: Double,
    val viento: Double,
    val descripcion: String,
    // hora de la medición, "hh:mm"
    val hora: String,
    // máxima que queda del día y a qué hora
    val maximaRestante: Double,
    val horaMaxima: String,
    // próximas horas para la tarjeta (máx 6)
    val proximasHoras: List<HoraPronostico>
)

data class HoraPronostico(val hora: String, val temperatura: Double, val humedad: Double)

// aviso para los galpones según el pronóstico
data class AvisoClima(val nivel: Estado, val mensaje: String)

object InterpretadorClima {

    // pasa la respuesta de open-meteo al modelo, null si viene incompleta
    fun desde(dto: PronosticoDto): ClimaExterior? {
        val actual = dto.current ?: return null
        val horas = dto.hourly?.let { h ->
            val n = minOf(h.time.size, h.temperatura.size, h.humedad.size)
            (0 until n).map { i -> HoraPronostico(h.time[i].hora(), h.temperatura[i], h.humedad[i]) to h.time[i] }
        } ?: emptyList()

        // solo las horas desde ahora en adelante (las fechas iso se comparan como texto)
        val inicioHora = actual.time.take(13) // "2026-11-29t15"
        val restantes = horas.filter { (_, iso) -> iso.take(13) >= inicioHora }.map { it.first }
        val maxima = restantes.maxByOrNull { it.temperatura }

        return ClimaExterior(
            temperatura = actual.temperatura,
            humedad = actual.humedad,
            viento = actual.viento,
            descripcion = descripcion(actual.codigoClima),
            hora = actual.time.hora(),
            maximaRestante = maxima?.temperatura ?: actual.temperatura,
            horaMaxima = maxima?.hora ?: actual.time.hora(),
            proximasHoras = restantes.take(6)
        )
    }

    // avisa si la máxima del día llega a los umbrales, null si no hay riesgo
    fun aviso(clima: ClimaExterior, umbrales: Umbrales): AvisoClima? = when {
        clima.maximaRestante >= umbrales.tempCritico -> AvisoClima(
            Estado.CRITICO,
            "Se esperan ${"%.1f".format(clima.maximaRestante)} °C a las ${clima.horaMaxima}. " +
                "Riesgo alto de estrés térmico: prepara ventilación y bebederos antes de esa hora."
        )
        clima.maximaRestante >= umbrales.tempAdvertencia -> AvisoClima(
            Estado.ADVERTENCIA,
            "Se esperan ${"%.1f".format(clima.maximaRestante)} °C a las ${clima.horaMaxima}. " +
                "Revisa la ventilación de los galpones."
        )
        else -> null
    }

    // códigos wmo de open-meteo
    fun descripcion(codigo: Int): String = when (codigo) {
        0 -> "Despejado"
        1 -> "Mayormente despejado"
        2 -> "Parcialmente nublado"
        3 -> "Nublado"
        45, 48 -> "Niebla"
        51, 53, 55, 56, 57 -> "Llovizna"
        61, 63, 65, 66, 67 -> "Lluvia"
        71, 73, 75, 77 -> "Nieve"
        80, 81, 82 -> "Chubascos"
        95, 96, 99 -> "Tormenta"
        else -> "Sin descripción"
    }

    // "2026-11-29t15:00" → "15:00"
    private fun String.hora(): String = substringAfter('T', this).take(5)
}
