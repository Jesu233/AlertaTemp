package com.example.appalertagalpones.data.remote

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class ErroresRedTest {

    private fun http(codigo: Int) = HttpException(Response.error<Any>(codigo, "".toResponseBody(null)))

    @Test
    fun exitoDevuelveElValor() = runTest {
        assertEquals(5, llamadaSegura { 5 }.getOrNull())
    }

    @Test
    fun error401SeTraduceAMensaje() = runTest {
        val e = llamadaSegura<Int> { throw http(401) }.exceptionOrNull() as ErrorServidor
        assertEquals("Usuario o contraseña incorrectos", e.message)
        assertEquals(401, e.codigo)
    }

    @Test
    fun sinConexion() = runTest {
        val e = llamadaSegura<Int> { throw IOException("timeout") }.exceptionOrNull()!!
        assertTrue(e.mensaje().contains("No se pudo conectar"))
        assertTrue(e.cause is IOException)
    }

    @Test
    fun errorInesperado() = runTest {
        val e = llamadaSegura<Int> { throw IllegalStateException("boom") }.exceptionOrNull()!!
        assertEquals("Error inesperado: boom", e.mensaje())
    }

    @Test
    fun laCancelacionNoSeAtrapa() = runTest {
        try {
            llamadaSegura<Int> { throw CancellationException("cancelado") }
            fail("Debía relanzar la cancelación")
        } catch (e: CancellationException) {
            assertEquals("cancelado", e.message)
        }
    }

    @Test
    fun mensajesHttp() {
        assertTrue(mensajeHttp(400).startsWith("Datos inválidos"))
        assertTrue(mensajeHttp(404).contains("ya no existe"))
        assertEquals("El registro ya existe", mensajeHttp(409))
        assertEquals("Error interno del servidor (500)", mensajeHttp(500))
        assertEquals("Error del servidor (418)", mensajeHttp(418))
    }

    @Test
    fun mensajePorDefecto() {
        assertEquals("Error desconocido", RuntimeException().mensaje())
    }
}
