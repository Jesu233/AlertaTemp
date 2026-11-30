package com.example.appalertagalpones.ui.viewmodel

import androidx.lifecycle.viewModelScope
import com.example.appalertagalpones.data.MonitoreoRepository
import com.example.appalertagalpones.data.PreferenciasRepository
import com.example.appalertagalpones.data.model.Alerta
import com.example.appalertagalpones.data.model.Estado
import com.example.appalertagalpones.data.model.Usuario
import com.example.appalertagalpones.data.remote.ErrorServidor
import com.example.appalertagalpones.util.Datos
import com.example.appalertagalpones.util.MainDispatcherRule
import com.example.appalertagalpones.util.Notificador
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

// ojo: GalponesViewModel tiene un bucle infinito (sync + delay de 1 min)
// no usar runTest acá, adelanta el tiempo y el bucle gira hasta llenar la memoria
// con runBlocking el delay queda en pausa, y en el @After se cancela el viewmodel
class GalponesViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val repo = mockk<MonitoreoRepository>()
    private val preferencias = mockk<PreferenciasRepository>()
    private val notificador = mockk<Notificador>(relaxed = true)
    private val sesion = MutableStateFlow<Usuario?>(Datos.supervisor)
    private val alertasNuevas = MutableSharedFlow<Alerta>(extraBufferCapacity = 8)
    private val creados = mutableListOf<GalponesViewModel>()

    private fun crear() = GalponesViewModel(repo, preferencias, notificador).also { creados += it }

    @Before
    fun setUp() {
        every { preferencias.usuario } returns sesion
        every { repo.alertasNuevas } returns alertasNuevas
        every { repo.galpones } returns flowOf(
            listOf(
                Datos.galpon(1, Estado.CRITICO),
                Datos.galpon(2, Estado.NORMAL),
                Datos.galpon(3, Estado.ADVERTENCIA),
                Datos.galpon(4, Estado.CRITICO, supervisorId = "supervisor2")
            )
        )
        coEvery { repo.sincronizar(any()) } returns Result.success(emptyList())
        coEvery { repo.obtenerGalpon(1) } returns Datos.galpon(1, Estado.CRITICO)
        coEvery { repo.obtenerGalpon(4) } returns Datos.galpon(4, Estado.CRITICO, supervisorId = "supervisor2")
    }

    @After
    fun tearDown() {
        // parar el bucle de cada viewmodel creado
        creados.forEach { it.viewModelScope.cancel() }
    }

    @Test
    fun conSesionSincronizaAlIniciar() {
        crear()
        coVerify(exactly = 1) { repo.sincronizar(any()) }
    }

    @Test
    fun sinSesionNoSincroniza() {
        sesion.value = null
        crear()
        coVerify(exactly = 0) { repo.sincronizar(any()) }
    }

    @Test
    fun cuentaYFiltraLosGalponesDelSupervisor() = runBlocking {
        val vm = crear()

        val s = vm.uiState.first { it.galpones.isNotEmpty() }
        assertEquals(3, s.galpones.size) // el galpón 4 es de otro supervisor
        assertEquals(1, s.criticos)
        assertEquals(1, s.advertencias)
        assertEquals(1, s.normales)
        assertEquals(3_000L, s.ultimaActualizacionMs)

        vm.filtrar(Estado.CRITICO)
        assertEquals(listOf(1), vm.uiState.first { it.filtro == Estado.CRITICO }.galpones.map { it.id })

        vm.filtrar(Estado.CRITICO) // segundo toque quita el filtro
        assertNull(vm.uiState.first { it.filtro == null && it.galpones.size == 3 }.filtro)
    }

    @Test
    fun sinConexionMuestraElAviso() = runBlocking {
        val vm = crear()
        coEvery { repo.sincronizar(any()) } returns Result.failure(ErrorServidor("sin conexión"))

        vm.refrescar()
        assertTrue(vm.uiState.first { it.sinConexion }.sinConexion)

        coEvery { repo.sincronizar(any()) } returns Result.success(emptyList())
        vm.refrescar()
        assertFalse(vm.uiState.first { !it.sinConexion }.sinConexion)
    }

    @Test
    fun alertaCriticaPropiaGeneraNotificacion() {
        crear()

        alertasNuevas.tryEmit(Datos.alerta(1, 1, Estado.CRITICO))

        verify { notificador.alertaCritica(1, "Galpón 1", any()) }
    }

    @Test
    fun noSeNotificaLoAjenoNiLasAdvertencias() {
        crear()

        alertasNuevas.tryEmit(Datos.alerta(2, 4, Estado.CRITICO)) // galpón de otro supervisor
        alertasNuevas.tryEmit(Datos.alerta(3, 1, Estado.ADVERTENCIA))

        verify(exactly = 0) { notificador.alertaCritica(any(), any(), any()) }
    }

    @Test
    fun laJefaturaNoRecibeNotificaciones() {
        sesion.value = Datos.jefatura
        crear()

        alertasNuevas.tryEmit(Datos.alerta(1, 1, Estado.CRITICO))

        verify(exactly = 0) { notificador.alertaCritica(any(), any(), any()) }
    }
}
