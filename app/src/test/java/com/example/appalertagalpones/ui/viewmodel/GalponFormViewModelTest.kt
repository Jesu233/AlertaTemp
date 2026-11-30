package com.example.appalertagalpones.ui.viewmodel

import com.example.appalertagalpones.data.MonitoreoRepository
import com.example.appalertagalpones.data.UsuariosRepository
import com.example.appalertagalpones.data.model.Rol
import com.example.appalertagalpones.data.remote.ErrorServidor
import com.example.appalertagalpones.data.remote.GalponRequest
import com.example.appalertagalpones.util.Datos
import com.example.appalertagalpones.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class GalponFormViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val repo = mockk<MonitoreoRepository>()
    private val usuarios = mockk<UsuariosRepository>()
    private lateinit var vm: GalponFormViewModel

    @Before
    fun setUp() {
        coEvery { usuarios.listarPorRol(Rol.OPERARIO) } returns Result.success(listOf(Datos.operario, Datos.operario2))
        coEvery { usuarios.listarPorRol(Rol.SUPERVISOR) } returns Result.success(listOf(Datos.supervisor))
        vm = GalponFormViewModel(repo, usuarios)
    }

    private fun completarFormulario() {
        vm.onFundo("  Fundo Nuevo ")
        vm.onSector("Sector C")
        vm.onNombre("Galpón 7")
        vm.onEdadDias("15")
        vm.onOperario(Datos.operario2)
        vm.onSupervisor(Datos.supervisor)
    }

    @Test
    fun nuevoCargaOperariosYSupervisores() {
        vm.prepararNuevo()

        val s = vm.uiState.value
        assertTrue(s.esNuevo)
        assertEquals(2, s.operarios.size)
        assertEquals(1, s.supervisores.size)
        assertNull(s.errorGeneral)
    }

    @Test
    fun formularioVacioMuestraErroresYNoGuarda() {
        vm.prepararNuevo()

        vm.guardar()

        val e = vm.uiState.value.errores
        assertNotNull(e.fundo)
        assertNotNull(e.sector)
        assertNotNull(e.nombre)
        assertNotNull(e.edadDias)
        assertNotNull(e.operario)
        assertNotNull(e.supervisor)
        coVerify(exactly = 0) { repo.crearGalpon(any()) }
    }

    @Test
    fun crearGalpon() {
        coEvery { repo.crearGalpon(any()) } returns Result.success(7)
        vm.prepararNuevo()
        completarFormulario()

        vm.guardar()

        coVerify {
            repo.crearGalpon(GalponRequest("Fundo Nuevo", "Sector C", "Galpón 7", 15, "operario2", "supervisor1"))
        }
        assertTrue(vm.uiState.value.guardado)
        assertFalse(vm.uiState.value.guardando)
    }

    @Test
    fun editarCargaLosDatosYActualiza() {
        coEvery { repo.obtenerGalpon(3) } returns Datos.galpon(3)
        coEvery { repo.actualizarGalpon(3, any()) } returns Result.success(Unit)
        vm.prepararEdicion(3)

        val s = vm.uiState.value
        assertFalse(s.esNuevo)
        assertEquals("Galpón 3", s.nombre)
        assertEquals("20", s.edadDias)
        assertEquals("operario1", s.operarioId)

        vm.onEdadDias("21")
        vm.guardar()

        coVerify { repo.actualizarGalpon(3, match { it.edadDias == 21 && it.nombre == "Galpón 3" }) }
        assertTrue(vm.uiState.value.guardado)
    }

    @Test
    fun errorDelServidorSeMuestra() {
        coEvery { repo.crearGalpon(any()) } returns Result.failure(ErrorServidor("Datos inválidos: revisa el formulario", 400))
        vm.prepararNuevo()
        completarFormulario()

        vm.guardar()

        assertEquals("Datos inválidos: revisa el formulario", vm.uiState.value.errorGeneral)
        assertFalse(vm.uiState.value.guardado)
    }

    @Test
    fun siNoCarganLosResponsablesSeAvisa() {
        coEvery { usuarios.listarPorRol(Rol.SUPERVISOR) } returns Result.failure(ErrorServidor("sin conexión"))

        vm.prepararNuevo()

        assertTrue(vm.uiState.value.errorGeneral!!.contains("responsables"))
        assertTrue(vm.uiState.value.supervisores.isEmpty())
    }

    @Test
    fun validacionEnVivo() {
        vm.onEdadDias("100")
        assertNotNull(vm.uiState.value.errores.edadDias)
        vm.onEdadDias("10")
        assertNull(vm.uiState.value.errores.edadDias)
    }
}
