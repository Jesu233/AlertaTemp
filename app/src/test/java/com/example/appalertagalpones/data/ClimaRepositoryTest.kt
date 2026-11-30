package com.example.appalertagalpones.data

import com.example.appalertagalpones.data.remote.ApiConfig
import com.example.appalertagalpones.data.remote.ClimaActualDto
import com.example.appalertagalpones.data.remote.OpenMeteoService
import com.example.appalertagalpones.data.remote.PronosticoDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class ClimaRepositoryTest {

    private val service = mockk<OpenMeteoService>()
    private val repo = ClimaRepository(service)

    @Test
    fun consultaLaUbicacionDeLosFundos() = runTest {
        coEvery { service.pronostico(any(), any(), any(), any(), any(), any()) } returns
            PronosticoDto(ClimaActualDto("2026-11-29T12:00", 24.0, 45.0, 0, 8.0), null)

        val c = repo.climaActual().getOrThrow()

        assertEquals(24.0, c.temperatura, 0.0)
        assertEquals("Despejado", c.descripcion)
        coVerify { service.pronostico(ApiConfig.LATITUD_FUNDOS, ApiConfig.LONGITUD_FUNDOS, any(), any(), any(), any()) }
    }

    @Test
    fun sinInternetDaUnMensajeDeClima() = runTest {
        coEvery { service.pronostico(any(), any(), any(), any(), any(), any()) } throws IOException("sin red")

        val e = repo.climaActual().exceptionOrNull()!!

        assertTrue(e.message!!.contains("clima exterior"))
    }

    @Test
    fun respuestaVacia() = runTest {
        coEvery { service.pronostico(any(), any(), any(), any(), any(), any()) } returns PronosticoDto(null, null)

        val e = repo.climaActual().exceptionOrNull()!!

        assertEquals("Open-Meteo respondió sin datos de clima", e.message)
    }

    @Test
    fun otrosErroresSeMantienen() = runTest {
        coEvery { service.pronostico(any(), any(), any(), any(), any(), any()) } throws IllegalStateException("json")

        assertEquals("Error inesperado: json", repo.climaActual().exceptionOrNull()?.message)
    }
}
