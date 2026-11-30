package com.example.appalertagalpones.ui.viewmodel

import com.example.appalertagalpones.data.PreferenciasRepository
import com.example.appalertagalpones.data.UsuariosRepository
import com.example.appalertagalpones.data.model.Usuario
import com.example.appalertagalpones.data.remote.ErrorServidor
import com.example.appalertagalpones.util.Datos
import com.example.appalertagalpones.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class SesionViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val usuarioGuardado = MutableStateFlow<Usuario?>(null)
    private val preferencias = mockk<PreferenciasRepository>(relaxed = true)
    private val usuarios = mockk<UsuariosRepository>()

    private fun crear(recordar: Boolean = true): SesionViewModel {
        every { preferencias.recordarSesion } returns flowOf(recordar)
        every { preferencias.usuario } returns usuarioGuardado
        coEvery { preferencias.iniciarSesion(any(), any()) } coAnswers { usuarioGuardado.value = firstArg() }
        return SesionViewModel(preferencias, usuarios)
    }

    @Test
    fun alIniciarTerminaDeCargarSinUsuario() {
        val vm = crear()
        assertFalse(vm.cargando.value)
        assertNull(vm.usuario.value)
    }

    @Test
    fun sinMantenerSesionSeCierraLaAnterior() {
        crear(recordar = false)
        coVerify { preferencias.cerrarSesion() }
    }

    @Test
    fun validaElFormularioAntesDeLlamarAlServidor() {
        val vm = crear()
        vm.onUsuario("ab")
        assertNotNull(vm.login.value.errores.usuario)

        vm.ingresar()

        assertNotNull(vm.login.value.errores.clave)
        coVerify(exactly = 0) { usuarios.login(any(), any()) }
    }

    @Test
    fun loginCorrectoGuardaLaSesion() = runTest {
        coEvery { usuarios.login("operario1", "Galpon123") } returns Result.success(Datos.operario)
        val vm = crear()
        vm.onUsuario("operario1")
        vm.onClave("Galpon123")
        vm.onRecordar(false)

        vm.ingresar()

        coVerify { preferencias.iniciarSesion(Datos.operario, false) }
        assertEquals(Datos.operario, vm.usuario.value)
        assertEquals("", vm.login.value.usuario)
        assertFalse(vm.login.value.cargando)
    }

    @Test
    fun loginIncorrectoMuestraElMensajeDelServidor() = runTest {
        coEvery { usuarios.login(any(), any()) } returns Result.failure(ErrorServidor("Usuario o contraseña incorrectos", 401))
        val vm = crear()
        vm.onUsuario("operario1")
        vm.onClave("Galpon999")

        vm.ingresar()

        assertEquals("Usuario o contraseña incorrectos", vm.login.value.errorGeneral)
        assertFalse(vm.login.value.cargando)
    }

    @Test
    fun cerrarSesion() {
        val vm = crear()
        vm.cerrarSesion()
        coVerify { preferencias.cerrarSesion() }
    }
}
