package com.example.appalertagalpones.data.remote

import com.example.appalertagalpones.data.model.AtencionAlerta
import com.example.appalertagalpones.util.Datos
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

// tests de RetrofitMonitoreoApi y FakeMonitoreoApi
class MonitoreoApiTest {

    // ---------- RetrofitMonitoreoApi ----------

    private val service = mockk<MonitoreoService>(relaxed = true)
    private val retrofitApi = RetrofitMonitoreoApi(service)

    @Test
    fun retrofitDelegaEnElServicio() = runTest {
        val request = GalponRequest("F", "S", "G", 10, "operario1", "supervisor1")
        coEvery { service.galpones() } returns listOf(Datos.galponDto(1))
        coEvery { service.lecturas() } returns listOf(Datos.lectura(1, 27.0))
        coEvery { service.crearGalpon(request) } returns Datos.galponDto(7)
        coEvery { service.actualizarGalpon(7, request) } returns Datos.galponDto(7)
        coEvery { service.alertas() } returns listOf(Datos.alerta(1, 1))
        coEvery { service.crearAlerta(any()) } returns Datos.alerta(2, 1)
        coEvery { service.acciones() } returns listOf(Datos.accion(1, 1))
        coEvery { service.registrarAccion(any()) } returns Datos.accion(2, 1)

        assertEquals(1, retrofitApi.galpones().size)
        assertEquals(27.0, retrofitApi.lecturas().first().temperatura, 0.0)
        assertEquals(7, retrofitApi.crearGalpon(request).id)
        assertEquals(7, retrofitApi.actualizarGalpon(7, request).id)
        assertEquals(1, retrofitApi.alertas().size)
        assertEquals(2L, retrofitApi.crearAlerta(Datos.alerta(0, 1)).id)
        assertEquals(1, retrofitApi.acciones().size)
        assertEquals(2L, retrofitApi.registrarAccion(Datos.accion(0, 1)).id)

        retrofitApi.simular(3, 34.0, 80.0)
        retrofitApi.restablecer(3)
        retrofitApi.cambiarAtencion(5L, AtencionAlerta.ATENDIDA)
        retrofitApi.registrarMedicion(Datos.medicion(1, 100L))

        coVerify { service.simular(3, SimulacionRequest(34.0, 80.0)) }
        coVerify { service.restablecer(3) }
        coVerify { service.cambiarAtencion(5L, AtencionRequest("ATENDIDA")) }
        coVerify { service.registrarMedicion(any()) }
    }

    @Test
    fun eliminarGalponConRespuestaExitosa() = runTest {
        coEvery { service.eliminarGalpon(4) } returns Response.success(Unit)
        retrofitApi.eliminarGalpon(4)
        coVerify { service.eliminarGalpon(4) }
    }

    @Test
    fun eliminarGalponConErrorLanzaHttpException() = runTest {
        coEvery { service.eliminarGalpon(4) } returns Response.error(404, "".toResponseBody(null))
        try {
            retrofitApi.eliminarGalpon(4)
            fail("Debía lanzar HttpException")
        } catch (e: HttpException) {
            assertEquals(404, e.code())
        }
    }

    // ---------- FakeMonitoreoApi ----------

    private val fake = FakeMonitoreoApi().apply { fallosAleatorios = false }

    @Test
    fun fakeTraeLosSeisGalpones() = runTest {
        assertEquals(6, fake.galpones().size)
        val lecturas = fake.lecturas()
        assertEquals(6, lecturas.size)
        assertTrue(lecturas.all { it.humedad in 50.0..68.0 })
    }

    @Test
    fun fakeSimularYRestablecer() = runTest {
        fake.simular(2, 35.0, 85.0)
        val simulada = fake.lecturas().first { it.galponId == 2 }
        assertEquals(35.0, simulada.temperatura, 0.0)
        assertEquals(85.0, simulada.humedad, 0.0)

        fake.restablecer(2)
        assertTrue(fake.lecturas().first { it.galponId == 2 }.temperatura < 35.0)
    }

    @Test
    fun fakeCrudDeGalpones() = runTest {
        val creado = fake.crearGalpon(GalponRequest("Fundo Nuevo", "Sector C", "Galpón 7", 5, "operario1", "supervisor1"))
        assertEquals(7, creado.id)
        assertEquals(26.0, creado.temperaturaBase!!, 0.0)

        val editado = fake.actualizarGalpon(7, GalponRequest("Fundo Nuevo", "Sector D", "Galpón 7B", 6, "operario2", "supervisor2"))
        assertEquals("Galpón 7B", editado.nombre)
        assertEquals(7, fake.galpones().size)

        fake.eliminarGalpon(7)
        assertEquals(6, fake.galpones().size)
    }

    @Test(expected = IOException::class)
    fun fakeEditarInexistenteFalla() = runTest {
        fake.actualizarGalpon(99, GalponRequest("F", "S", "G", 1, "o", "s"))
    }

    @Test
    fun fakeAlertasYAcciones() = runTest {
        val a1 = fake.crearAlerta(Datos.alerta(0, 1))
        val a2 = fake.crearAlerta(Datos.alerta(0, 2))
        assertEquals(listOf(1L, 2L), listOf(a1.id, a2.id))

        fake.cambiarAtencion(a2.id, AtencionAlerta.EN_ATENCION)
        assertEquals("EN_ATENCION", fake.alertas().first { it.id == 2L }.atencion)

        val accion = fake.registrarAccion(Datos.accion(0, 1))
        assertEquals(1L, accion.id)
        assertEquals(1, fake.acciones().size)
        assertEquals("ATENDIDA", fake.alertas().first { it.id == 1L }.atencion)

        fake.registrarMedicion(Datos.medicion(1, 1L))
        fake.eliminarGalpon(1)
        assertTrue(fake.alertas().none { it.galponId == 1 })
        assertTrue(fake.acciones().isEmpty())
    }

    @Test
    fun fakeConFallosPuedePerderConexion() = runTest {
        val conFallos = FakeMonitoreoApi() // falla el 10 % de las lecturas
        var fallos = 0
        repeat(200) {
            try {
                conFallos.lecturas()
            } catch (e: IOException) {
                fallos++
            }
        }
        assertTrue(fallos in 1..199)
        assertEquals(6, conFallos.lecturas(sinFallos = true).size)
    }
}
