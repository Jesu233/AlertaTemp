package com.example.appalertagalpones.ui.viewmodel

import com.example.appalertagalpones.data.FotoStorage
import com.example.appalertagalpones.data.MonitoreoRepository
import com.example.appalertagalpones.data.PreferenciasRepository
import com.example.appalertagalpones.data.model.AccionRegistrada
import com.example.appalertagalpones.data.model.TipoAccion
import com.example.appalertagalpones.data.remote.ErrorServidor
import com.example.appalertagalpones.util.Datos
import com.example.appalertagalpones.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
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

class AccionViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val repo = mockk<MonitoreoRepository>()
    private val preferencias = mockk<PreferenciasRepository>()
    private val fotos = mockk<FotoStorage>(relaxed = true)
    private lateinit var vm: AccionViewModel

    @Before
    fun setUp() {
        coEvery { repo.obtenerGalpon(2) } returns Datos.galpon(2)
        every { preferencias.usuario } returns flowOf(Datos.operario)
        vm = AccionViewModel(repo, preferencias, fotos)
        vm.prepararFormulario(2)
    }

    @Test
    fun prepararCargaGalponYUsuario() {
        assertEquals("Galpón 2", vm.uiState.value.galponNombre)
        assertEquals("Carlos Rojas", vm.uiState.value.usuarioNombre)
    }

    @Test
    fun formularioIncompleto() {
        vm.guardar()

        assertNotNull(vm.uiState.value.errores.tipo)
        assertNotNull(vm.uiState.value.errores.descripcion)
        coVerify(exactly = 0) { repo.registrarAccion(any()) }
    }

    @Test
    fun guardarEnviaLaAccionAlServidor() = runTest {
        val enviada = slot<AccionRegistrada>()
        coEvery { repo.registrarAccion(capture(enviada)) } returns Result.success(Unit)
        vm.onTipo(TipoAccion.BEBEDEROS)
        vm.onDescripcion("  Se ajustó la altura de los bebederos  ")

        vm.guardar()
        vm.uiState.first { it.guardado } // la foto se procesa en Dispatchers.IO

        assertEquals("operario1", enviada.captured.usuarioId)
        assertEquals(2, enviada.captured.galponId)
        assertEquals("BEBEDEROS", enviada.captured.tipo)
        assertEquals("Se ajustó la altura de los bebederos", enviada.captured.descripcion)
        assertNull(enviada.captured.fotoPath)
    }

    @Test
    fun guardarConErrorDelServidor() = runTest {
        coEvery { repo.registrarAccion(any()) } returns Result.failure(ErrorServidor("No se pudo conectar con el servidor."))
        vm.onTipo(TipoAccion.REVISION)
        vm.onDescripcion("Revisión de condiciones del galpón")

        vm.guardar()
        val s = vm.uiState.first { it.errorGeneral != null }

        assertEquals("No se pudo conectar con el servidor.", s.errorGeneral)
        assertTrue(!s.guardado && !s.guardando)
    }

    @Test
    fun imagenSinResultadoNoCambiaElOrigen() {
        vm.imagenDesdeCamara(null)
        assertEquals("", vm.uiState.value.imagen.origen)
        vm.imagenDesdeGaleria(null)
        assertEquals("", vm.uiState.value.imagen.origen)
        vm.limpiarImagen()
        assertNull(vm.uiState.value.imagen.uri)
    }
}
