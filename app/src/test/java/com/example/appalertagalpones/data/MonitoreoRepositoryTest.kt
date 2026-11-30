package com.example.appalertagalpones.data

import com.example.appalertagalpones.data.model.Alerta
import com.example.appalertagalpones.data.model.AtencionAlerta
import com.example.appalertagalpones.data.model.Estado
import com.example.appalertagalpones.data.model.Medicion
import com.example.appalertagalpones.data.model.Umbrales
import com.example.appalertagalpones.data.remote.GalponRequest
import com.example.appalertagalpones.data.remote.MonitoreoApi
import com.example.appalertagalpones.util.Datos
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

class MonitoreoRepositoryTest {

    private val dao = mockk<MonitoreoDao>(relaxed = true)
    private val api = mockk<MonitoreoApi>()
    private val preferencias = mockk<PreferenciasRepository>()
    private lateinit var repo: MonitoreoRepository

    @Before
    fun setUp() {
        every { preferencias.umbrales } returns flowOf(Umbrales())
        repo = MonitoreoRepository(dao, api, preferencias)
    }

    // lo mínimo para que sincronizar() corra sin datos
    private fun servidorVacio() {
        coEvery { api.galpones() } returns emptyList()
        coEvery { api.lecturas(any()) } returns emptyList()
        coEvery { api.alertas() } returns emptyList()
        coEvery { api.acciones() } returns emptyList()
    }

    @Test
    fun sincronizarGuardaMedicionesYCreaAlertaCuandoCambiaElEstado() = runTest {
        val remota = Datos.alerta(10, 2)
        coEvery { api.galpones() } returns listOf(Datos.galponDto(1), Datos.galponDto(2))
        coEvery { api.lecturas(false) } returns listOf(Datos.lectura(1, 26.0), Datos.lectura(2, 34.0))
        coEvery { dao.obtenerGalpon(1) } returns Datos.galpon(1, Estado.NORMAL)
        coEvery { dao.obtenerGalpon(2) } returns Datos.galpon(2, Estado.NORMAL)
        coEvery { api.registrarMedicion(any()) } returns Unit
        val enviada = slot<Alerta>()
        coEvery { api.crearAlerta(capture(enviada)) } returns remota
        coEvery { api.alertas() } returns listOf(remota)
        coEvery { api.acciones() } returns listOf(Datos.accion(3, 1))

        val nuevas = repo.sincronizar().getOrThrow()

        assertEquals(listOf(remota), nuevas)
        assertEquals(2, enviada.captured.galponId)
        assertEquals(Estado.CRITICO.name, enviada.captured.tipo)
        coVerify(exactly = 2) { api.registrarMedicion(any()) }
        coVerify(exactly = 2) { dao.insertarMedicion(any()) }
        coVerify(exactly = 2) { dao.guardarGalpon(any()) }
        coVerify { dao.eliminarGalponesExcepto(listOf(1, 2)) }
        coVerify { dao.guardarAlertas(listOf(remota)) }
        coVerify { dao.eliminarAlertasExcepto(listOf(10L)) }
        coVerify { dao.eliminarAccionesExcepto(listOf(3L)) }
    }

    @Test
    fun sincronizarNoRepiteAlertaSiElEstadoNoCambia() = runTest {
        servidorVacio()
        coEvery { api.galpones() } returns listOf(Datos.galponDto(2))
        coEvery { api.lecturas(any()) } returns listOf(Datos.lectura(2, 34.0))
        coEvery { dao.obtenerGalpon(2) } returns Datos.galpon(2, Estado.CRITICO)
        coEvery { api.registrarMedicion(any()) } returns Unit

        val nuevas = repo.sincronizar().getOrThrow()

        assertTrue(nuevas.isEmpty())
        coVerify(exactly = 0) { api.crearAlerta(any()) }
    }

    @Test
    fun sincronizarIgnoraLecturasDeGalponesDesconocidos() = runTest {
        servidorVacio()
        coEvery { api.lecturas(any()) } returns listOf(Datos.lectura(99, 40.0))

        repo.sincronizar()

        coVerify(exactly = 0) { dao.guardarGalpon(any()) }
    }

    @Test
    fun sincronizarSinConexionDevuelveError() = runTest {
        coEvery { api.galpones() } throws IOException("sin red")

        val r = repo.sincronizar()

        assertTrue(r.isFailure)
        coVerify(exactly = 0) { dao.guardarGalpon(any()) }
    }

    @Test
    fun actualizarAtencionVaAlServidorYLuegoARoom() = runTest {
        coEvery { api.cambiarAtencion(5L, AtencionAlerta.EN_ATENCION) } returns Unit

        assertTrue(repo.actualizarAtencion(5L, AtencionAlerta.EN_ATENCION).isSuccess)
        coVerify { dao.actualizarAtencion(5L, "EN_ATENCION") }
    }

    @Test
    fun siElServidorFallaNoSeCambiaRoom() = runTest {
        coEvery { api.cambiarAtencion(any(), any()) } throws IOException("sin red")

        assertTrue(repo.actualizarAtencion(5L, AtencionAlerta.ATENDIDA).isFailure)
        coVerify(exactly = 0) { dao.actualizarAtencion(any(), any()) }
    }

    @Test
    fun registrarAccionGuardaLaRespuestaYAtiendeLasAlertas() = runTest {
        val guardada = Datos.accion(8, 3)
        coEvery { api.registrarAccion(any()) } returns guardada

        assertTrue(repo.registrarAccion(Datos.accion(0, 3)).isSuccess)
        coVerify { dao.guardarAcciones(listOf(guardada)) }
        coVerify { dao.atenderAlertasDeGalpon(3) }
    }

    @Test
    fun crearGalponDevuelveElIdYSincroniza() = runTest {
        servidorVacio()
        val datos = GalponRequest("Fundo", "Sector", "Galpón 7", 10, "operario1", "supervisor1")
        coEvery { api.crearGalpon(datos) } returns Datos.galponDto(7)

        assertEquals(7, repo.crearGalpon(datos).getOrThrow())
        coVerify { api.lecturas(true) }
    }

    @Test
    fun actualizarGalponConErrorNoSincroniza() = runTest {
        val datos = GalponRequest("Fundo", "Sector", "Galpón 7", 10, "operario1", "supervisor1")
        coEvery { api.actualizarGalpon(7, datos) } throws IOException("sin red")

        assertTrue(repo.actualizarGalpon(7, datos).isFailure)
        coVerify(exactly = 0) { api.lecturas(any()) }
    }

    @Test
    fun actualizarGalponCorrecto() = runTest {
        servidorVacio()
        val datos = GalponRequest("Fundo", "Sector", "Galpón 7", 10, "operario1", "supervisor1")
        coEvery { api.actualizarGalpon(7, datos) } returns Datos.galponDto(7)

        assertTrue(repo.actualizarGalpon(7, datos).isSuccess)
        coVerify { api.galpones() }
    }

    @Test
    fun eliminarGalponLimpiaLaCache() = runTest {
        coEvery { api.eliminarGalpon(4) } returns Unit

        assertTrue(repo.eliminarGalpon(4).isSuccess)
        coVerify { dao.eliminarAccionesDeGalpon(4) }
        coVerify { dao.eliminarAlertasDeGalpon(4) }
        coVerify { dao.eliminarMedicionesDeGalpon(4) }
        coVerify { dao.eliminarGalpon(4) }
    }

    @Test
    fun simularEnviaLosValoresYSincroniza() = runTest {
        servidorVacio()
        coEvery { api.simular(2, 35.0, 85.0) } returns Unit

        assertTrue(repo.simular(2, 35.0, 85.0).isSuccess)
        coVerify { api.lecturas(true) }
    }

    @Test
    fun simularConErrorNoSincroniza() = runTest {
        coEvery { api.simular(any(), any(), any()) } throws IOException("sin red")

        assertTrue(repo.simular(2, 35.0, 85.0).isFailure)
        coVerify(exactly = 0) { api.lecturas(any()) }
    }

    @Test
    fun restablecerSimulacion() = runTest {
        servidorVacio()
        coEvery { api.restablecer(2) } returns Unit

        assertTrue(repo.restablecerSimulacion(2).isSuccess)

        coEvery { api.restablecer(3) } throws IOException("sin red")
        assertTrue(repo.restablecerSimulacion(3).isFailure)
    }

    @Test
    fun lecturasDesdeRoom() = runTest {
        val mediciones = listOf(Datos.medicion(1, 100L))
        every { dao.observarMediciones(1, 50L) } returns flowOf(mediciones)
        every { dao.observarGalpon(1) } returns flowOf(Datos.galpon(1))
        every { dao.observarAccionesDeGalpon(1) } returns flowOf(emptyList())
        coEvery { dao.obtenerGalpon(1) } returns Datos.galpon(1)

        val leidas: List<Medicion> = mutableListOf<Medicion>().also { lista ->
            repo.mediciones(1, 50L).collect { lista.addAll(it) }
        }
        assertEquals(mediciones, leidas)
        repo.galpon(1).collect { assertEquals(1, it?.id) }
        repo.accionesDe(1).collect { assertTrue(it.isEmpty()) }
        assertEquals("Galpón 1", repo.obtenerGalpon(1)?.nombre)
        verify { dao.observarMediciones(1, 50L) }
    }
}
