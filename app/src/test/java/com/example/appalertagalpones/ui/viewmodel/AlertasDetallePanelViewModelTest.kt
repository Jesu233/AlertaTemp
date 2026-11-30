package com.example.appalertagalpones.ui.viewmodel

import com.example.appalertagalpones.data.MonitoreoRepository
import com.example.appalertagalpones.data.PreferenciasRepository
import com.example.appalertagalpones.data.UsuariosRepository
import com.example.appalertagalpones.data.model.AtencionAlerta
import com.example.appalertagalpones.data.model.Estado
import com.example.appalertagalpones.data.model.Usuario
import com.example.appalertagalpones.data.remote.ErrorServidor
import com.example.appalertagalpones.util.Datos
import com.example.appalertagalpones.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class AlertasDetallePanelViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val repo = mockk<MonitoreoRepository>()
    private val preferencias = mockk<PreferenciasRepository>()
    private val usuarios = mockk<UsuariosRepository>()
    private val sesion = MutableStateFlow<Usuario?>(Datos.supervisor)

    private val ahora = System.currentTimeMillis()
    private val galpones = listOf(
        Datos.galpon(1, Estado.CRITICO),
        Datos.galpon(2, Estado.ADVERTENCIA),
        Datos.galpon(3, Estado.NORMAL, supervisorId = "supervisor2", fundo = "Fundo El Peumo")
    )
    private val alertas = listOf(
        Datos.alerta(1, 1, Estado.CRITICO, AtencionAlerta.PENDIENTE, ahora),
        Datos.alerta(2, 2, Estado.ADVERTENCIA, AtencionAlerta.ATENDIDA, ahora - 3L * 24 * 3_600_000),
        Datos.alerta(3, 3, Estado.CRITICO, AtencionAlerta.PENDIENTE, ahora)
    )

    @Before
    fun setUp() {
        every { preferencias.usuario } returns sesion
        every { repo.galpones } returns flowOf(galpones)
        every { repo.alertas } returns flowOf(alertas)
        every { repo.todasLasAcciones } returns flowOf(listOf(Datos.accion(1, 1), Datos.accion(2, 3)))
    }

    // ---------- alertas ----------

    @Test
    fun elSupervisorVeSoloLasAlertasDeSusGalpones() = runTest {
        val vm = AlertasViewModel(repo, preferencias)
        val s = vm.uiState.first { it.alertas.isNotEmpty() }
        assertEquals(listOf(1L, 2L), s.alertas.map { it.id })
        assertEquals(1, s.pendientes)
        assertEquals(listOf(1, 2), s.galpones.map { it.id })
    }

    @Test
    fun filtrosDeAlertas() = runTest {
        val vm = AlertasViewModel(repo, preferencias)

        vm.filtrarTipo(Estado.ADVERTENCIA)
        assertEquals(listOf(2L), vm.uiState.first { it.filtros.tipo == Estado.ADVERTENCIA }.alertas.map { it.id })

        vm.filtrarTipo(null)
        vm.filtrarFecha(FiltroFecha.ULTIMAS_24H)
        assertEquals(listOf(1L), vm.uiState.first { it.filtros.fecha == FiltroFecha.ULTIMAS_24H }.alertas.map { it.id })

        vm.filtrarFecha(FiltroFecha.TODAS)
        vm.filtrarGalpon(2)
        assertEquals(listOf(2L), vm.uiState.first { it.filtros.galponId == 2 }.alertas.map { it.id })
    }

    @Test
    fun tomarYAtenderAlertas() {
        coEvery { repo.actualizarAtencion(any(), any()) } returns Result.success(Unit)
        val vm = AlertasViewModel(repo, preferencias)

        vm.tomarAlerta(1L)
        vm.marcarAtendida(1L)

        coVerify { repo.actualizarAtencion(1L, AtencionAlerta.EN_ATENCION) }
        coVerify { repo.actualizarAtencion(1L, AtencionAlerta.ATENDIDA) }
        assertNull(vm.error.value)
    }

    @Test
    fun errorAlCambiarLaAtencion() {
        coEvery { repo.actualizarAtencion(any(), any()) } returns Result.failure(ErrorServidor("sin conexión"))
        val vm = AlertasViewModel(repo, preferencias)

        vm.tomarAlerta(1L)
        assertEquals("sin conexión", vm.error.value)

        vm.limpiarError()
        assertNull(vm.error.value)
    }

    // ---------- detalle ----------

    private fun detalle(): DetalleViewModel {
        every { repo.galpon(1) } returns flowOf(galpones[0])
        every { repo.mediciones(1, any()) } returns flowOf(listOf(Datos.medicion(1, ahora)))
        every { repo.accionesDe(1) } returns flowOf(
            listOf(Datos.accion(1, 1, usuarioId = "operario1"), Datos.accion(2, 1, usuarioId = "operario9"))
        )
        coEvery { usuarios.buscar("operario1") } returns Datos.operario
        coEvery { usuarios.buscar("supervisor1") } returns Datos.supervisor
        return DetalleViewModel(repo, preferencias, usuarios)
    }

    @Test
    fun detalleMuestraGalponYResponsables() = runTest {
        val vm = detalle()
        vm.seleccionarGalpon(1)

        val s = vm.uiState.first { it.galpon != null }

        assertEquals(1, s.galpon!!.id)
        assertEquals(1, s.mediciones.size)
        assertEquals(2, s.acciones.size) // el supervisor ve todas
        assertEquals("Carlos Rojas", s.operario?.nombre)
        assertEquals("Andrea Fuentes", s.supervisor?.nombre)
    }

    @Test
    fun elOperarioSoloVeSusAcciones() = runTest {
        sesion.value = Datos.operario
        val vm = detalle()
        vm.seleccionarGalpon(1)

        val s = vm.uiState.first { it.galpon != null }

        assertEquals(listOf("operario1"), s.acciones.map { it.usuarioId })
    }

    @Test
    fun cambiarPeriodo() = runTest {
        val vm = detalle()
        vm.seleccionarGalpon(1)
        vm.cambiarPeriodo(PeriodoGrafico.TODO)
        assertEquals(PeriodoGrafico.TODO, vm.uiState.first { it.periodo == PeriodoGrafico.TODO }.periodo)
    }

    @Test
    fun sinGalponSeleccionado() = runTest {
        val vm = detalle()
        assertNull(vm.uiState.first { it.usuario != null }.galpon)
    }

    @Test
    fun eliminarGalpon() {
        coEvery { repo.eliminarGalpon(1) } returns Result.success(Unit)
        val vm = detalle()
        vm.seleccionarGalpon(1)

        var resultado: String? = "pendiente"
        vm.eliminarGalpon { resultado = it }

        assertNull(resultado)
        coVerify { repo.eliminarGalpon(1) }
    }

    @Test
    fun eliminarGalponConError() {
        coEvery { repo.eliminarGalpon(1) } returns Result.failure(ErrorServidor("El registro ya no existe en el servidor", 404))
        val vm = detalle()
        vm.seleccionarGalpon(1)

        var resultado: String? = null
        vm.eliminarGalpon { resultado = it }

        assertEquals("El registro ya no existe en el servidor", resultado)
    }

    // ---------- panel general ----------

    @Test
    fun panelResumeLosGalponesVisibles() = runTest {
        sesion.value = Datos.jefatura
        val vm = PanelViewModel(repo, preferencias)

        val s = vm.uiState.first { it.totalGalpones > 0 }

        assertEquals(3, s.totalGalpones)
        assertEquals(1, s.criticos)
        assertEquals(1, s.advertencias)
        assertEquals(1, s.normales)
        assertEquals(2, s.alertasPendientes)
        assertEquals(2, s.fundos.size)
        assertEquals(2, s.ultimasAcciones.size)
        assertTrue(s.fundos.any { it.fundo == "Fundo El Peumo" && it.total == 1 })
    }
}
