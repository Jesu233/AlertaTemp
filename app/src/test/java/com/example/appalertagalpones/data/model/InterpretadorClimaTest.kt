package com.example.appalertagalpones.data.model

import com.example.appalertagalpones.data.remote.ClimaActualDto
import com.example.appalertagalpones.data.remote.ClimaPorHoraDto
import com.example.appalertagalpones.data.remote.PronosticoDto
import com.example.appalertagalpones.util.Datos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InterpretadorClimaTest {

    // 24 horas: sube hasta las 15:00 (33 °c) y después baja
    private fun pronostico(horaActual: String = "2026-11-29T12:00"): PronosticoDto {
        val horas = (0..23).map { "2026-11-29T%02d:00".format(it) }
        val temps = (0..23).map { h -> if (h <= 15) 15.0 + h * 1.2 else 33.0 - (h - 15) * 1.5 }
        return PronosticoDto(
            current = ClimaActualDto(horaActual, 29.4, 35.0, 1, 12.0),
            hourly = ClimaPorHoraDto(horas, temps, horas.map { 40.0 })
        )
    }

    @Test
    fun convierteLaRespuestaDeOpenMeteo() {
        val c = InterpretadorClima.desde(pronostico())!!
        assertEquals(29.4, c.temperatura, 0.0)
        assertEquals(35.0, c.humedad, 0.0)
        assertEquals(12.0, c.viento, 0.0)
        assertEquals("Mayormente despejado", c.descripcion)
        assertEquals("12:00", c.hora)
    }

    @Test
    fun calculaLaMaximaDeLoQueQuedaDelDia() {
        val c = InterpretadorClima.desde(pronostico())!!
        assertEquals(33.0, c.maximaRestante, 0.001)
        assertEquals("15:00", c.horaMaxima)
        assertEquals(6, c.proximasHoras.size)
        assertEquals("12:00", c.proximasHoras.first().hora)
    }

    @Test
    fun ignoraLasHorasQueYaPasaron() {
        // a las 20:00 ya pasaron los 33 °c, la máxima que queda es la de las 20:00
        val c = InterpretadorClima.desde(pronostico("2026-11-29T20:15"))!!
        assertEquals("20:00", c.horaMaxima)
        assertTrue(c.maximaRestante < 33.0)
    }

    @Test
    fun sinDatosActualesDevuelveNull() {
        assertNull(InterpretadorClima.desde(PronosticoDto(current = null, hourly = null)))
    }

    @Test
    fun sinPronosticoPorHoraUsaLaTemperaturaActual() {
        val c = InterpretadorClima.desde(PronosticoDto(ClimaActualDto("2026-11-29T10:00", 22.0, 50.0, 3, 5.0), null))!!
        assertEquals(22.0, c.maximaRestante, 0.0)
        assertEquals("10:00", c.horaMaxima)
        assertTrue(c.proximasHoras.isEmpty())
    }

    @Test
    fun avisoSegunUmbrales() {
        val u = Umbrales() // advertencia 28, crítico 32
        assertEquals(Estado.CRITICO, InterpretadorClima.aviso(Datos.clima(33.0), u)?.nivel)
        val advertencia = InterpretadorClima.aviso(Datos.clima(29.0), u)
        assertNotNull(advertencia)
        assertEquals(Estado.ADVERTENCIA, advertencia!!.nivel)
        assertTrue(advertencia.mensaje.contains("15:00"))
        assertNull(InterpretadorClima.aviso(Datos.clima(25.0), u))
    }

    @Test
    fun descripcionDeCodigos() {
        assertEquals("Despejado", InterpretadorClima.descripcion(0))
        assertEquals("Parcialmente nublado", InterpretadorClima.descripcion(2))
        assertEquals("Nublado", InterpretadorClima.descripcion(3))
        assertEquals("Niebla", InterpretadorClima.descripcion(45))
        assertEquals("Llovizna", InterpretadorClima.descripcion(53))
        assertEquals("Lluvia", InterpretadorClima.descripcion(63))
        assertEquals("Nieve", InterpretadorClima.descripcion(73))
        assertEquals("Chubascos", InterpretadorClima.descripcion(81))
        assertEquals("Tormenta", InterpretadorClima.descripcion(95))
        assertEquals("Sin descripción", InterpretadorClima.descripcion(999))
    }
}
