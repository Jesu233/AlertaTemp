package com.example.appalertagalpones.ui.viewmodel

import com.example.appalertagalpones.data.UsuariosRepository
import com.example.appalertagalpones.data.remote.ErrorServidor
import com.example.appalertagalpones.data.remote.SolicitudRecuperacionResponse
import com.example.appalertagalpones.util.MainDispatcherRule
import com.example.appalertagalpones.util.Notificador
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RecuperacionViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val usuarios = mockk<UsuariosRepository>()
    private val notificador = mockk<Notificador>()
    private val vm = RecuperacionViewModel(usuarios, notificador)

    private val respuesta = SolicitudRecuperacionResponse("Te enviamos un código de verificación. Vence en 10 minutos.", 10, "123456")

    private fun pedirCodigo(notificado: Boolean = true) {
        coEvery { usuarios.solicitarRecuperacion("operario1", "carlos@ejemplo.cl") } returns Result.success(respuesta)
        every { notificador.codigoRecuperacion("123456", 10) } returns notificado
        vm.reiniciar("operario1")
        vm.onCorreo("carlos@ejemplo.cl")
        vm.solicitarCodigo()
    }

    @Test
    fun reiniciarTraeElUsuarioDelLogin() {
        vm.reiniciar(" operario1 ")

        assertEquals("operario1", vm.uiState.value.usuario)
        assertEquals(PasoRecuperacion.SOLICITAR, vm.uiState.value.paso)
    }

    @Test
    fun datosInvalidosNoPidenCodigo() {
        vm.onUsuario("ab")
        vm.onCorreo("malo")

        vm.solicitarCodigo()

        assertNotNull(vm.uiState.value.errores.usuario)
        assertNotNull(vm.uiState.value.errores.correo)
        coVerify(exactly = 0) { usuarios.solicitarRecuperacion(any(), any()) }
    }

    @Test
    fun elCodigoLlegaComoNotificacion() {
        pedirCodigo(notificado = true)

        val s = vm.uiState.value
        assertEquals(PasoRecuperacion.RESTABLECER, s.paso)
        assertNull(s.codigoEnPantalla)
        assertTrue(s.aviso!!.contains("Revisa tus notificaciones"))
        verify { notificador.codigoRecuperacion("123456", 10) }
    }

    @Test
    fun sinPermisoDeNotificacionesElCodigoSeMuestraEnPantalla() {
        pedirCodigo(notificado = false)

        assertEquals("123456", vm.uiState.value.codigoEnPantalla)
    }

    @Test
    fun cuentaQueNoExisteMuestraElError() {
        coEvery { usuarios.solicitarRecuperacion(any(), any()) } returns
            Result.failure(ErrorServidor("No hay ninguna cuenta con ese usuario y correo", 404))
        vm.onUsuario("operario1")
        vm.onCorreo("otro@ejemplo.cl")

        vm.solicitarCodigo()

        assertEquals(PasoRecuperacion.SOLICITAR, vm.uiState.value.paso)
        assertEquals("No hay ninguna cuenta con ese usuario y correo", vm.uiState.value.errorGeneral)
    }

    @Test
    fun elCodigoSoloAceptaNumerosYMaximo6() {
        vm.onCodigo("12a34567")
        assertEquals("123456", vm.uiState.value.codigo)
    }

    @Test
    fun restablecerValidaAntesDeEnviar() {
        pedirCodigo()

        vm.onCodigo("123")
        vm.onClave("corta")
        vm.onConfirmacion("otra")
        vm.restablecer()

        val e = vm.uiState.value.errores
        assertNotNull(e.codigo)
        assertNotNull(e.clave)
        assertNotNull(e.confirmacion)
        coVerify(exactly = 0) { usuarios.restablecerClave(any(), any(), any()) }
    }

    @Test
    fun restablecerCorrecto() {
        pedirCodigo()
        coEvery { usuarios.restablecerClave("operario1", "123456", "Nueva1234") } returns Result.success(Unit)

        vm.onCodigo("123456")
        vm.onClave("Nueva1234")
        vm.onConfirmacion("Nueva1234")
        vm.restablecer()

        assertEquals(PasoRecuperacion.LISTO, vm.uiState.value.paso)
        assertEquals("", vm.uiState.value.clave)
    }

    @Test
    fun codigoIncorrectoMuestraElMotivo() {
        pedirCodigo()
        coEvery { usuarios.restablecerClave(any(), any(), any()) } returns
            Result.failure(ErrorServidor("Código incorrecto. Te quedan 4 intentos", 400))

        vm.onCodigo("000000")
        vm.onClave("Nueva1234")
        vm.onConfirmacion("Nueva1234")
        vm.restablecer()

        assertEquals(PasoRecuperacion.RESTABLECER, vm.uiState.value.paso)
        assertEquals("Código incorrecto. Te quedan 4 intentos", vm.uiState.value.errorGeneral)
    }

    @Test
    fun volverAlInicioPermiteCorregirLosDatos() {
        pedirCodigo(notificado = false)

        vm.volverAlInicio()

        assertEquals(PasoRecuperacion.SOLICITAR, vm.uiState.value.paso)
        assertNull(vm.uiState.value.codigoEnPantalla)
        assertEquals("carlos@ejemplo.cl", vm.uiState.value.correo)
    }
}
