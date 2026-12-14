package com.example.appalertagalpones.ui.viewmodel

import com.example.appalertagalpones.data.PreferenciasRepository
import com.example.appalertagalpones.data.UsuariosRepository
import com.example.appalertagalpones.data.model.Rol
import com.example.appalertagalpones.data.remote.ErrorServidor
import com.example.appalertagalpones.data.remote.UsuarioRequest
import com.example.appalertagalpones.util.Datos
import com.example.appalertagalpones.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class UsuariosYFormularioViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val usuarios = mockk<UsuariosRepository>()
    private val preferencias = mockk<PreferenciasRepository>().also {
        every { it.usuario } returns flowOf(Datos.admin)
    }

    // ---------- lista de cuentas (admin) ----------

    private fun listaVM(): UsuariosViewModel {
        coEvery { usuarios.listarTodos() } returns Result.success(listOf(Datos.admin, Datos.operario, Datos.supervisor))
        return UsuariosViewModel(usuarios, preferencias).also { it.cargar() }
    }

    @Test
    fun cargaTodasLasCuentasYSabeCualEsLaPropia() {
        val vm = listaVM()

        val s = vm.uiState.value
        assertEquals(3, s.usuarios.size)
        assertEquals("admin1", s.actual)
        assertFalse(s.cargando)
    }

    @Test
    fun filtraPorRol() {
        val vm = listaVM()

        vm.filtrar(Rol.OPERARIO)
        assertEquals(listOf("operario1"), vm.uiState.value.visibles.map { it.usuario })

        vm.filtrar(null)
        assertEquals(3, vm.uiState.value.visibles.size)
    }

    @Test
    fun errorAlCargarSeMuestra() {
        coEvery { usuarios.listarTodos() } returns Result.failure(ErrorServidor("Sin conexión"))
        val vm = UsuariosViewModel(usuarios, preferencias)

        vm.cargar()

        assertEquals("Sin conexión", vm.uiState.value.error)
    }

    @Test
    fun eliminarQuitaLaCuentaDeLaLista() {
        val vm = listaVM()
        coEvery { usuarios.eliminar("operario1") } returns Result.success(Unit)

        vm.eliminar(Datos.operario)

        assertEquals(2, vm.uiState.value.usuarios.size)
        assertEquals("Cuenta de Carlos Rojas eliminada", vm.uiState.value.mensaje)
        vm.mensajeMostrado()
        assertNull(vm.uiState.value.mensaje)
    }

    @Test
    fun noSePuedeEliminarLaPropiaCuenta() {
        val vm = listaVM()

        vm.eliminar(Datos.admin)

        assertEquals("No puedes eliminar tu propia cuenta", vm.uiState.value.mensaje)
        coVerify(exactly = 0) { usuarios.eliminar(any()) }
    }

    @Test
    fun errorAlEliminarSeAvisa() {
        val vm = listaVM()
        coEvery { usuarios.eliminar(any()) } returns Result.failure(ErrorServidor("El registro ya no existe en el servidor"))

        vm.eliminar(Datos.operario)

        assertEquals(3, vm.uiState.value.usuarios.size)
        assertEquals("El registro ya no existe en el servidor", vm.uiState.value.mensaje)
    }

    // ---------- registro y edición ----------

    private val form = UsuarioFormViewModel(usuarios)

    private fun completarRegistro() {
        form.onUsuario("operario7")
        form.onNombre("Nuevo Operario")
        form.onRol(Rol.OPERARIO)
        form.onTelefono("+56 9 1234 5678")
        form.onCorreo("nuevo@ejemplo.cl")
        form.onClave("Clave1234")
        form.onConfirmacion("Clave1234")
    }

    @Test
    fun registroVacioMuestraTodosLosErrores() {
        form.prepararNuevo()

        form.guardar()

        val e = form.uiState.value.errores
        assertNotNull(e.usuario)
        assertNotNull(e.nombre)
        assertNotNull(e.rol)
        assertNotNull(e.telefono)
        assertNotNull(e.correo)
        assertNotNull(e.clave)
        assertNotNull(e.confirmacion)
        coVerify(exactly = 0) { usuarios.registrar(any()) }
    }

    @Test
    fun registrarTrabajador() {
        val enviado = slot<UsuarioRequest>()
        coEvery { usuarios.registrar(capture(enviado)) } returns Result.success(Datos.operario)
        form.prepararNuevo()
        completarRegistro()

        form.guardar()

        assertTrue(form.uiState.value.guardado)
        assertEquals("operario7", enviado.captured.usuario)
        assertEquals("OPERARIO", enviado.captured.rol)
        assertEquals("Clave1234", enviado.captured.clave)
    }

    @Test
    fun registroConClavesDistintasNoSeEnvia() {
        form.prepararNuevo()
        completarRegistro()
        form.onConfirmacion("Otra12345")

        form.guardar()

        assertEquals("Las contraseñas no coinciden", form.uiState.value.errores.confirmacion)
        coVerify(exactly = 0) { usuarios.registrar(any()) }
    }

    @Test
    fun usuarioRepetidoMuestraElError() {
        coEvery { usuarios.registrar(any()) } returns Result.failure(ErrorServidor("Ya existe una cuenta con el usuario operario7"))
        form.prepararNuevo()
        completarRegistro()

        form.guardar()

        assertFalse(form.uiState.value.guardado)
        assertEquals("Ya existe una cuenta con el usuario operario7", form.uiState.value.errorGeneral)
    }

    @Test
    fun editarSinClaveNoLaCambia() {
        val enviado = slot<UsuarioRequest>()
        coEvery { usuarios.actualizar(capture(enviado)) } returns Result.success(Datos.operario)
        form.prepararEdicion(Datos.operario, esPropio = false)
        assertFalse(form.uiState.value.esNuevo)
        assertEquals("Carlos Rojas", form.uiState.value.nombre)

        form.onRol(Rol.SUPERVISOR)
        form.guardar()

        assertTrue(form.uiState.value.guardado)
        assertNull(enviado.captured.clave)
        assertEquals("SUPERVISOR", enviado.captured.rol)
    }

    @Test
    fun editarConClaveNuevaPideConfirmarla() {
        coEvery { usuarios.actualizar(any()) } returns Result.success(Datos.operario)
        form.prepararEdicion(Datos.operario, esPropio = false)

        form.onClave("Nueva1234")
        form.guardar()
        assertEquals("Repite la contraseña", form.uiState.value.errores.confirmacion)

        form.onConfirmacion("Nueva1234")
        form.guardar()
        assertTrue(form.uiState.value.guardado)
    }

    @Test
    fun elAdminNoPuedeCambiarSuPropioRol() {
        form.prepararEdicion(Datos.admin, esPropio = true)

        form.onRol(Rol.OPERARIO)

        assertEquals(Rol.ADMINISTRADOR, form.uiState.value.rol)
    }
}
