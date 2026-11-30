package com.example.appalertagalpones.ui.viewmodel

import com.example.appalertagalpones.data.ClimaRepository
import com.example.appalertagalpones.data.PreferenciasRepository
import com.example.appalertagalpones.data.UsuariosRepository
import com.example.appalertagalpones.data.model.Estado
import com.example.appalertagalpones.data.model.Rol
import com.example.appalertagalpones.data.model.Umbrales
import com.example.appalertagalpones.data.remote.ErrorServidor
import com.example.appalertagalpones.util.Datos
import com.example.appalertagalpones.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class ContactosYClimaViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    // ---------- contactos (ms-usuarios) ----------

    private val usuarios = mockk<UsuariosRepository>()

    @Test
    fun contactosCargaLosSupervisores() {
        coEvery { usuarios.listarPorRol(Rol.SUPERVISOR) } returns Result.success(listOf(Datos.supervisor))
        val vm = ContactosViewModel(usuarios)

        vm.cargar()

        assertEquals(listOf(Datos.supervisor), vm.uiState.value.supervisores)
        assertFalse(vm.uiState.value.cargando)
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun contactosSinConexionMuestraError() {
        coEvery { usuarios.listarPorRol(Rol.SUPERVISOR) } returns Result.failure(ErrorServidor("No se pudo conectar"))
        val vm = ContactosViewModel(usuarios)

        vm.cargar()

        assertEquals("No se pudo conectar", vm.uiState.value.error)
    }

    // ---------- clima (api externa) ----------

    private val clima = mockk<ClimaRepository>()
    private val preferencias = mockk<PreferenciasRepository>().also {
        every { it.umbrales } returns flowOf(Umbrales())
    }

    @Test
    fun climaConMaximaAltaGeneraAviso() {
        coEvery { clima.climaActual(any(), any()) } returns Result.success(Datos.clima(maxima = 33.0))
        val vm = ClimaViewModel(clima, preferencias)

        vm.cargar()

        val s = vm.uiState.value
        assertEquals(33.0, s.clima!!.maximaRestante, 0.0)
        assertEquals(Estado.CRITICO, s.aviso?.nivel)
        assertFalse(s.cargando)
    }

    @Test
    fun climaTemplado() {
        coEvery { clima.climaActual(any(), any()) } returns Result.success(Datos.clima(maxima = 24.0))
        val vm = ClimaViewModel(clima, preferencias)

        vm.cargar()

        assertNull(vm.uiState.value.aviso)
    }

    @Test
    fun climaConErrorMuestraMensaje() {
        coEvery { clima.climaActual(any(), any()) } returns Result.failure(ErrorServidor("No se pudo obtener el clima exterior."))
        val vm = ClimaViewModel(clima, preferencias)

        vm.cargar()

        assertEquals("No se pudo obtener el clima exterior.", vm.uiState.value.error)
        assertNull(vm.uiState.value.clima)
    }
}
