package com.example.appalertagalpones.data

import com.example.appalertagalpones.data.model.Rol
import com.example.appalertagalpones.data.remote.CambioClaveRequest
import com.example.appalertagalpones.data.remote.LoginRequest
import com.example.appalertagalpones.data.remote.PerfilRequest
import com.example.appalertagalpones.data.remote.RestablecerClaveRequest
import com.example.appalertagalpones.data.remote.SolicitudRecuperacionRequest
import com.example.appalertagalpones.data.remote.SolicitudRecuperacionResponse
import com.example.appalertagalpones.data.remote.UsuarioRequest
import com.example.appalertagalpones.data.remote.UsuarioDto
import com.example.appalertagalpones.data.remote.UsuariosService
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class UsuariosRepositoryTest {

    private val service = mockk<UsuariosService>()
    private val repo = UsuariosRepository(service)

    private val dtoOperario = UsuarioDto("operario1", "Carlos Rojas", "OPERARIO", "+56 9 1", "c@ejemplo.cl")
    private val dtoSupervisor = UsuarioDto("supervisor1", "Andrea Fuentes", "SUPERVISOR", "+56 9 2", "a@ejemplo.cl")

    @Test
    fun loginCorrectoDevuelveElUsuarioSinClave() = runTest {
        coEvery { service.login(LoginRequest("operario1", "Galpon123")) } returns dtoOperario

        val u = repo.login("  operario1 ", "Galpon123").getOrThrow()

        assertEquals("Carlos Rojas", u.nombre)
        assertEquals(Rol.OPERARIO, u.rol)
        assertEquals("", u.clave)
    }

    @Test
    fun loginIncorrecto() = runTest {
        coEvery { service.login(any()) } throws HttpException(Response.error<Any>(401, "".toResponseBody(null)))

        val r = repo.login("operario1", "Mala1234")

        assertTrue(r.isFailure)
        assertEquals("Usuario o contraseña incorrectos", r.exceptionOrNull()?.message)
    }

    @Test
    fun listarPorRolEnviaElRol() = runTest {
        coEvery { service.listar("SUPERVISOR") } returns listOf(dtoSupervisor)

        val lista = repo.listarPorRol(Rol.SUPERVISOR).getOrThrow()

        assertEquals(listOf("supervisor1"), lista.map { it.usuario })
    }

    @Test
    fun buscarUsaLaCacheDespuesDeLaPrimeraVez() = runTest {
        coEvery { service.buscar("supervisor1") } returns dtoSupervisor

        repo.buscar("supervisor1")
        val segunda = repo.buscar("supervisor1")

        assertEquals("Andrea Fuentes", segunda?.nombre)
        coVerify(exactly = 1) { service.buscar("supervisor1") }
    }

    @Test
    fun buscarAprovechaLosUsuariosListados() = runTest {
        coEvery { service.listar("SUPERVISOR") } returns listOf(dtoSupervisor)
        repo.listarPorRol(Rol.SUPERVISOR)

        assertEquals("Andrea Fuentes", repo.buscar("supervisor1")?.nombre)
        coVerify(exactly = 0) { service.buscar(any()) }
    }

    @Test
    fun buscarSinIdOSinConexionDevuelveNull() = runTest {
        coEvery { service.buscar("operario9") } throws IOException("sin red")

        assertNull(repo.buscar(null))
        assertNull(repo.buscar(""))
        assertNull(repo.buscar("operario9"))
    }

    // ---------- registro, edición y perfil ----------

    private fun error(codigo: Int) = HttpException(Response.error<Any>(codigo, "".toResponseBody(null)))

    private val nuevo = UsuarioRequest("operario7", "Clave1234", "Nuevo Operario", "OPERARIO", "+56 9 1234 5678", "n@ejemplo.cl")
    private val dtoNuevo = UsuarioDto("operario7", "Nuevo Operario", "OPERARIO", "+56 9 1234 5678", "n@ejemplo.cl")

    @Test
    fun listarTodosNoMandaRol() = runTest {
        coEvery { service.listar(null) } returns listOf(dtoOperario, dtoSupervisor)

        assertEquals(2, repo.listarTodos().getOrThrow().size)
        coVerify { service.listar(null) }
    }

    @Test
    fun registrarDevuelveElUsuarioCreado() = runTest {
        coEvery { service.crear(nuevo) } returns dtoNuevo

        assertEquals("Nuevo Operario", repo.registrar(nuevo).getOrThrow().nombre)
        assertEquals("Nuevo Operario", repo.buscar("operario7")?.nombre)
    }

    @Test
    fun registrarUsuarioRepetidoDaUnMensajeClaro() = runTest {
        coEvery { service.crear(any()) } throws error(409)

        assertEquals("Ya existe una cuenta con el usuario operario7", repo.registrar(nuevo).exceptionOrNull()?.message)
    }

    @Test
    fun actualizarUsaElUsuarioDeLaRuta() = runTest {
        coEvery { service.actualizar("operario7", nuevo) } returns dtoNuevo

        assertTrue(repo.actualizar(nuevo).isSuccess)
        coVerify { service.actualizar("operario7", nuevo) }
    }

    @Test
    fun eliminarCorrectoYConError() = runTest {
        coEvery { service.eliminar("operario7") } returns Response.success(Unit)
        coEvery { service.eliminar("nadie") } returns Response.error(404, "".toResponseBody(null))

        assertTrue(repo.eliminar("operario7").isSuccess)
        assertFalse(repo.eliminar("nadie").isSuccess)
    }

    @Test
    fun actualizarPerfilDevuelveLosDatosNuevos() = runTest {
        val datos = PerfilRequest("Carlos R.", "+56 9 9999 9999", "nuevo@ejemplo.cl")
        coEvery { service.actualizarPerfil("operario1", datos) } returns dtoOperario.copy(nombre = "Carlos R.")

        assertEquals("Carlos R.", repo.actualizarPerfil("operario1", datos).getOrThrow().nombre)
    }

    @Test
    fun cambiarClaveCorrecta() = runTest {
        coEvery { service.cambiarClave("operario1", CambioClaveRequest("Galpon123", "Nueva1234")) } returns Response.success(Unit)

        assertTrue(repo.cambiarClave("operario1", "Galpon123", "Nueva1234").isSuccess)
    }

    @Test
    fun cambiarClaveConLaActualMala() = runTest {
        coEvery { service.cambiarClave(any(), any()) } returns Response.error(403, "".toResponseBody(null))

        val r = repo.cambiarClave("operario1", "mala", "Nueva1234")

        assertEquals("La contraseña actual no es correcta", r.exceptionOrNull()?.message)
    }

    // ---------- recuperación de contraseña ----------

    @Test
    fun solicitarRecuperacionDevuelveElCodigo() = runTest {
        coEvery { service.solicitarRecuperacion(SolicitudRecuperacionRequest("operario1", "c@ejemplo.cl")) } returns
            SolicitudRecuperacionResponse("Te enviamos un código", 10, "123456")

        val r = repo.solicitarRecuperacion(" operario1 ", " c@ejemplo.cl ").getOrThrow()

        assertEquals("123456", r.codigoSimulado)
        assertEquals(10, r.minutosValidez)
    }

    @Test
    fun solicitarRecuperacionConDatosQueNoCalzan() = runTest {
        coEvery { service.solicitarRecuperacion(any()) } throws error(404)

        val r = repo.solicitarRecuperacion("operario1", "otro@ejemplo.cl")

        assertEquals("No hay ninguna cuenta con ese usuario y correo", r.exceptionOrNull()?.message)
    }

    @Test
    fun restablecerClaveCorrecto() = runTest {
        coEvery { service.restablecerClave(RestablecerClaveRequest("operario1", "123456", "Nueva1234")) } returns Response.success(Unit)

        assertTrue(repo.restablecerClave("operario1", "123456", "Nueva1234").isSuccess)
    }

    @Test
    fun restablecerClaveMuestraElMotivoQueMandaElServidor() = runTest {
        val cuerpo = "{\"status\":400,\"error\":\"Código incorrecto. Te quedan 4 intentos\"}".toResponseBody(null)
        coEvery { service.restablecerClave(any()) } returns Response.error(400, cuerpo)

        val r = repo.restablecerClave("operario1", "000000", "Nueva1234")

        assertEquals("Código incorrecto. Te quedan 4 intentos", r.exceptionOrNull()?.message)
    }

    @Test
    fun restablecerClaveSinCuerpoUsaElMensajeGenerico() = runTest {
        coEvery { service.restablecerClave(any()) } returns Response.error(400, "".toResponseBody(null))

        assertEquals("Datos inválidos: revisa el formulario", repo.restablecerClave("operario1", "000000", "Nueva1234").exceptionOrNull()?.message)
    }
}
