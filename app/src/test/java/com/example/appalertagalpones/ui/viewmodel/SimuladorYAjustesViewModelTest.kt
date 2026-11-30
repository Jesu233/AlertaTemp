package com.example.appalertagalpones.ui.viewmodel

import com.example.appalertagalpones.data.MonitoreoRepository
import com.example.appalertagalpones.data.PreferenciasRepository
import com.example.appalertagalpones.data.model.Umbrales
import com.example.appalertagalpones.data.remote.ErrorServidor
import com.example.appalertagalpones.util.Datos
import com.example.appalertagalpones.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class SimuladorYAjustesViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val repo = mockk<MonitoreoRepository>()
    private val preferencias = mockk<PreferenciasRepository>(relaxed = true)

    @Before
    fun setUp() {
        every { repo.galpones } returns flowOf(listOf(Datos.galpon(1), Datos.galpon(2, operarioId = "operario2")))
        every { preferencias.usuario } returns flowOf(Datos.operario)
        every { preferencias.umbrales } returns flowOf(Umbrales())
    }

    // ---------- simulador ----------

    @Test
    fun elOperarioSoloVeSusGalpones() = runTest {
        val vm = SimuladorViewModel(repo, preferencias)
        val s = vm.uiState.first { it.galpones.isNotEmpty() }
        assertEquals(listOf(1), s.galpones.map { it.id })
    }

    @Test
    fun aplicarSinGalponMuestraError() = runTest {
        val vm = SimuladorViewModel(repo, preferencias)
        vm.aplicar()
        val s = vm.uiState.first { it.form.errores.galpon != null }
        assertEquals("Selecciona un galpón", s.form.errores.galpon)
        coVerify(exactly = 0) { repo.simular(any(), any(), any()) }
    }

    @Test
    fun aplicarLecturaSimulada() = runTest {
        coEvery { repo.simular(1, 34.0, 82.0) } returns Result.success(emptyList())
        val vm = SimuladorViewModel(repo, preferencias)
        vm.seleccionarGalpon(Datos.galpon(1))
        vm.onTemperatura("34")
        vm.onHumedad("82")

        vm.aplicar()

        val s = vm.uiState.first { it.form.mensaje != null }
        assertTrue(s.form.mensaje!!.startsWith("Lectura aplicada"))
        assertTrue(s.form.mensaje!!.contains("Crítico"))
    }

    @Test
    fun aplicarConValoresFueraDeRango() = runTest {
        val vm = SimuladorViewModel(repo, preferencias)
        vm.seleccionarGalpon(Datos.galpon(1))
        vm.onTemperatura("80")
        vm.aplicar()
        val s = vm.uiState.first { it.form.errores.temperatura != null }
        assertNotNull(s.form.errores.temperatura)
        coVerify(exactly = 0) { repo.simular(any(), any(), any()) }
    }

    @Test
    fun aplicarConErrorDelServidor() = runTest {
        coEvery { repo.simular(any(), any(), any()) } returns Result.failure(ErrorServidor("No se pudo conectar"))
        val vm = SimuladorViewModel(repo, preferencias)
        vm.seleccionarGalpon(Datos.galpon(1))

        vm.aplicar()

        val s = vm.uiState.first { it.form.mensaje != null }
        assertEquals("No se pudo aplicar la lectura: No se pudo conectar", s.form.mensaje)
    }

    @Test
    fun forzarCriticaUsaElUmbralMasUnoComaCinco() = runTest {
        coEvery { repo.simular(any(), any(), any()) } returns Result.success(emptyList())
        val vm = SimuladorViewModel(repo, preferencias)

        vm.forzarCritica()
        assertEquals("Selecciona un galpón", vm.uiState.first { it.form.errores.galpon != null }.form.errores.galpon)

        vm.seleccionarGalpon(Datos.galpon(1))
        vm.forzarCritica()
        coVerify { repo.simular(1, 33.5, 60.0) }
    }

    @Test
    fun restablecer() = runTest {
        coEvery { repo.restablecerSimulacion(1) } returns Result.success(emptyList())
        val vm = SimuladorViewModel(repo, preferencias)

        vm.restablecer()
        assertNotNull(vm.uiState.first { it.form.errores.galpon != null }.form.errores.galpon)

        vm.seleccionarGalpon(Datos.galpon(1))
        vm.restablecer()
        assertTrue(vm.uiState.first { it.form.mensaje != null }.form.mensaje!!.startsWith("Simulación restablecida"))
    }

    @Test
    fun restablecerConError() = runTest {
        coEvery { repo.restablecerSimulacion(1) } returns Result.failure(ErrorServidor("sin conexión"))
        val vm = SimuladorViewModel(repo, preferencias)
        vm.seleccionarGalpon(Datos.galpon(1))

        vm.restablecer()

        assertEquals("No se pudo restablecer: sin conexión", vm.uiState.first { it.form.mensaje != null }.form.mensaje)
    }

    // ---------- ajustes (umbrales en datastore) ----------

    @Test
    fun ajustesCargaLosUmbralesGuardados() {
        val vm = AjustesViewModel(preferencias)
        assertEquals("28.0", vm.uiState.value.tempAdvertencia)
        assertEquals("80.0", vm.uiState.value.humCritico)
    }

    @Test
    fun ajustesRechazaUmbralesIncoherentes() {
        val vm = AjustesViewModel(preferencias)
        vm.onTempCritico("27")
        vm.onHumCritico("65")

        vm.guardar()

        assertNotNull(vm.uiState.value.errores.tempCritico)
        assertNotNull(vm.uiState.value.errores.humCritico)
        coVerify(exactly = 0) { preferencias.guardarUmbrales(any()) }
    }

    @Test
    fun ajustesGuardaUmbralesValidos() {
        val vm = AjustesViewModel(preferencias)
        vm.onTempAdvertencia("29")
        vm.onTempCritico("33,5")
        vm.onHumAdvertencia("72")
        vm.onHumCritico("85")

        vm.guardar()

        coVerify { preferencias.guardarUmbrales(Umbrales(29.0, 33.5, 72.0, 85.0)) }
        assertTrue(vm.uiState.value.guardado)
        assertNull(vm.uiState.value.errores.tempCritico)
    }

    @Test
    fun ajustesValidaCadaCampo() {
        val vm = AjustesViewModel(preferencias)
        vm.onHumAdvertencia("abc")
        assertNotNull(vm.uiState.value.errores.humAdvertencia)
        vm.guardar()
        coVerify(exactly = 0) { preferencias.guardarUmbrales(any()) }
    }
}
