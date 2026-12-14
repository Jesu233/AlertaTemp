package com.example.appalertagalpones.ui.viewmodel

import com.example.appalertagalpones.data.PreferenciasRepository
import com.example.appalertagalpones.data.UsuariosRepository
import com.example.appalertagalpones.data.model.Usuario
import com.example.appalertagalpones.data.remote.ErrorServidor
import com.example.appalertagalpones.data.remote.PerfilRequest
import com.example.appalertagalpones.util.Datos
import com.example.appalertagalpones.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PerfilViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val sesion = MutableStateFlow<Usuario?>(Datos.operario)
    private val usuarios = mockk<UsuariosRepository>()
    private val preferencias = mockk<PreferenciasRepository>().also {
        every { it.usuario } returns sesion
        coEvery { it.actualizarUsuario(any()) } coAnswers { sesion.value = firstArg() }
    }

    private fun crear() = PerfilViewModel(usuarios, preferencias)

    @Test
    fun muestraElUsuarioDeLaSesion() {
        val vm = crear()
        assertEquals("Carlos Rojas", vm.uiState.value.usuario?.nombre)
    }

    @Test
    fun editarCargaLosDatosYCancelarVuelve() {
        val vm = crear()

        vm.editar()
        assertTrue(vm.uiState.value.editando)
        assertEquals("carlos@ejemplo.cl", vm.uiState.value.correo)

        vm.cancelarEdicion()
        assertFalse(vm.uiState.value.editando)
    }

    @Test
    fun datosInvalidosNoSeGuardan() {
        val vm = crear()
        vm.editar()

        vm.onNombre("")
        vm.onTelefono("123")
        vm.onCorreo("malo")
        vm.guardarPerfil()

        val e = vm.uiState.value.errores
        assertNotNull(e.nombre)
        assertNotNull(e.telefono)
        assertNotNull(e.correo)
        coVerify(exactly = 0) { usuarios.actualizarPerfil(any(), any()) }
    }

    @Test
    fun guardarPerfilActualizaLaSesion() {
        val editado = Datos.operario.copy(nombre = "Carlos Rojas P.", telefono = "+56 9 9999 9999")
        coEvery {
            usuarios.actualizarPerfil("operario1", PerfilRequest("Carlos Rojas P.", "+56 9 9999 9999", "carlos@ejemplo.cl"))
        } returns Result.success(editado)
        val vm = crear()
        vm.editar()

        vm.onNombre(" Carlos Rojas P. ")
        vm.onTelefono("+56 9 9999 9999")
        vm.guardarPerfil()

        val s = vm.uiState.value
        assertFalse(s.editando)
        assertEquals("Perfil actualizado", s.mensaje)
        assertEquals("Carlos Rojas P.", sesion.value?.nombre)
        coVerify { preferencias.actualizarUsuario(editado) }
    }

    @Test
    fun errorAlGuardarPerfilSeAvisaYSigueEditando() {
        coEvery { usuarios.actualizarPerfil(any(), any()) } returns Result.failure(ErrorServidor("Sin conexión"))
        val vm = crear()
        vm.editar()

        vm.guardarPerfil()

        assertTrue(vm.uiState.value.editando)
        assertEquals("Sin conexión", vm.uiState.value.mensaje)
        vm.mensajeMostrado()
        assertNull(vm.uiState.value.mensaje)
    }

    @Test
    fun cambioDeClaveValidaAntesDeEnviar() {
        val vm = crear()
        vm.abrirCambioClave()
        assertTrue(vm.uiState.value.dialogoClave)

        vm.onClaveActual("Galpon123")
        vm.onClaveNueva("Galpon123")
        vm.onConfirmacion("otra")
        vm.cambiarClave()

        val e = vm.uiState.value.erroresClave
        assertEquals("Debe ser distinta a la actual", e.nueva)
        assertEquals("Las contraseñas no coinciden", e.confirmacion)
        coVerify(exactly = 0) { usuarios.cambiarClave(any(), any(), any()) }
    }

    @Test
    fun cambioDeClaveCorrecto() {
        coEvery { usuarios.cambiarClave("operario1", "Galpon123", "Nueva1234") } returns Result.success(Unit)
        val vm = crear()
        vm.abrirCambioClave()

        vm.onClaveActual("Galpon123")
        vm.onClaveNueva("Nueva1234")
        vm.onConfirmacion("Nueva1234")
        vm.cambiarClave()

        assertFalse(vm.uiState.value.dialogoClave)
        assertEquals("Contraseña actualizada", vm.uiState.value.mensaje)
        assertEquals("", vm.uiState.value.claveActual)
    }

    @Test
    fun claveActualIncorrectaSeMuestraEnElDialogo() {
        coEvery { usuarios.cambiarClave(any(), any(), any()) } returns
            Result.failure(ErrorServidor("La contraseña actual no es correcta", 403))
        val vm = crear()
        vm.abrirCambioClave()

        vm.onClaveActual("Mala12345")
        vm.onClaveNueva("Nueva1234")
        vm.onConfirmacion("Nueva1234")
        vm.cambiarClave()

        assertTrue(vm.uiState.value.dialogoClave)
        assertEquals("La contraseña actual no es correcta", vm.uiState.value.errorClave)

        vm.cerrarCambioClave()
        assertFalse(vm.uiState.value.dialogoClave)
    }

    @Test
    fun sinSesionNoHaceNada() {
        sesion.value = null
        val vm = crear()

        vm.editar()
        vm.guardarPerfil()
        vm.cambiarClave()

        assertFalse(vm.uiState.value.editando)
        coVerify(exactly = 0) { usuarios.actualizarPerfil(any(), any()) }
    }
}
