package com.example.appalertagalpones.data

import com.example.appalertagalpones.data.model.Rol
import com.example.appalertagalpones.data.remote.LoginRequest
import com.example.appalertagalpones.data.remote.UsuarioDto
import com.example.appalertagalpones.data.remote.UsuariosService
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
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
}
