package com.example.appalertagalpones.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EvaluadorEstadoTest {

    private val u = Umbrales() // 28 / 32 °c y 70 / 80 %

    @Test
    fun valoresNormales() {
        val e = EvaluadorEstado.evaluar(26.0, 60.0, u)
        assertEquals(Estado.NORMAL, e.estado)
        assertEquals("Valores dentro del rango", e.motivo)
    }

    @Test
    fun advertenciaPorTemperatura() {
        val e = EvaluadorEstado.evaluar(29.0, 60.0, u)
        assertEquals(Estado.ADVERTENCIA, e.estado)
        assertTrue(e.motivo.startsWith("Temperatura"))
        assertTrue(e.motivo.endsWith("umbral de advertencia"))
    }

    @Test
    fun criticoPorHumedad() {
        val e = EvaluadorEstado.evaluar(26.0, 85.0, u)
        assertEquals(Estado.CRITICO, e.estado)
        assertTrue(e.motivo.startsWith("Humedad"))
    }

    @Test
    fun ganaElPeorDeLosDos() {
        val e = EvaluadorEstado.evaluar(33.0, 72.0, u)
        assertEquals(Estado.CRITICO, e.estado)
        assertTrue(e.motivo.contains("temperatura", ignoreCase = true))
        assertTrue(e.motivo.contains("humedad"))
    }

    @Test
    fun limitesExactos() {
        assertEquals(Estado.ADVERTENCIA, EvaluadorEstado.evaluar(28.0, 50.0, u).estado)
        assertEquals(Estado.CRITICO, EvaluadorEstado.evaluar(32.0, 50.0, u).estado)
        assertEquals(Estado.ADVERTENCIA, EvaluadorEstado.evaluar(20.0, 70.0, u).estado)
    }

    @Test
    fun conversionDeTextoAEstado() {
        assertEquals(Estado.CRITICO, "CRITICO".toEstado())
    }
}
