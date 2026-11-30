package com.example.appalertagalpones.ui.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidadoresTest {

    @Test
    fun usuario() {
        assertEquals("Ingresa tu usuario", Validadores.usuario(""))
        assertEquals("Mínimo 4 caracteres", Validadores.usuario("abc"))
        assertEquals("No puede contener espacios", Validadores.usuario("oper ario"))
        assertNull(Validadores.usuario("operario1"))
    }

    @Test
    fun clave() {
        assertEquals("Ingresa tu contraseña", Validadores.clave(""))
        assertEquals("Mínimo 8 caracteres", Validadores.clave("Ab1"))
        assertEquals("Debe incluir al menos un número", Validadores.clave("Galponxxx"))
        assertEquals("Debe incluir una mayúscula", Validadores.clave("galpon123"))
        assertNull(Validadores.clave("Galpon123"))
    }

    @Test
    fun descripcion() {
        assertEquals("Describe la acción realizada", Validadores.descripcion("  "))
        assertEquals("Mínimo 10 caracteres", Validadores.descripcion("corta"))
        assertEquals("Máximo 200 caracteres", Validadores.descripcion("a".repeat(201)))
        assertNull(Validadores.descripcion("Se revisó la ventilación"))
    }

    @Test
    fun numerosTemperaturaYHumedad() {
        assertEquals("Ingresa un número válido", Validadores.temperatura("abc"))
        assertNotNull(Validadores.temperatura("5"))
        assertNotNull(Validadores.temperatura("51"))
        assertNull(Validadores.temperatura("28,5"))
        assertNotNull(Validadores.humedad("10"))
        assertNull(Validadores.humedad("65"))
    }

    @Test
    fun coherenciaDeUmbrales() {
        assertNotNull(Validadores.coherencia(30.0, 28.0, "temperatura"))
        assertNotNull(Validadores.coherencia(30.0, 30.0, "temperatura"))
        assertNull(Validadores.coherencia(28.0, 32.0, "temperatura"))
    }

    @Test
    fun camposDelGalpon() {
        assertEquals("Ingresa el fundo", Validadores.textoObligatorio("", "el fundo"))
        assertEquals("Mínimo 2 caracteres", Validadores.textoObligatorio("A", "el sector"))
        assertEquals("Máximo 40 caracteres", Validadores.textoObligatorio("a".repeat(41), "el nombre"))
        assertNull(Validadores.textoObligatorio("Galpón 7", "el nombre"))

        assertEquals("Ingresa un número entero de días", Validadores.edadDias("doce"))
        assertEquals("Debe estar entre 0 y 70 días", Validadores.edadDias("-1"))
        assertEquals("Debe estar entre 0 y 70 días", Validadores.edadDias("71"))
        assertNull(Validadores.edadDias("35"))

        assertEquals("Selecciona el operario", Validadores.responsable(null, "operario"))
        assertNull(Validadores.responsable("operario1", "operario"))
    }

    @Test
    fun aDoubleAceptaComa() {
        assertEquals(28.5, " 28,5 ".aDouble()!!, 0.0)
        assertNull("x".aDouble())
    }
}
