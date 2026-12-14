package com.example.appalertagalpones.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appalertagalpones.data.UsuariosRepository
import com.example.appalertagalpones.data.model.Rol
import com.example.appalertagalpones.data.model.Usuario
import com.example.appalertagalpones.data.remote.UsuarioRequest
import com.example.appalertagalpones.data.remote.mensaje
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UsuarioFormErrores(
    val usuario: String? = null,
    val nombre: String? = null,
    val rol: String? = null,
    val telefono: String? = null,
    val correo: String? = null,
    val clave: String? = null,
    val confirmacion: String? = null
)

data class UsuarioFormUiState(
    val esNuevo: Boolean = true,
    val esPropio: Boolean = false,
    val usuario: String = "",
    val nombre: String = "",
    val rol: Rol? = null,
    val telefono: String = "",
    val correo: String = "",
    val clave: String = "",
    val confirmacion: String = "",
    val errores: UsuarioFormErrores = UsuarioFormErrores(),
    val guardando: Boolean = false,
    val guardado: Boolean = false,
    val errorGeneral: String? = null
)

// registro de trabajadores (post) y edición de cuentas (put), lo usa el administrador
// al registrar la clave es obligatoria, al editar es opcional (vacía = no se cambia)
class UsuarioFormViewModel(private val usuarios: UsuariosRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(UsuarioFormUiState())
    val uiState: StateFlow<UsuarioFormUiState> = _uiState.asStateFlow()

    // llamar antes de abrir el formulario vacío
    fun prepararNuevo() {
        _uiState.value = UsuarioFormUiState()
    }

    // esPropio = el admin editándose a sí mismo, no puede cambiarse el rol
    fun prepararEdicion(u: Usuario, esPropio: Boolean) {
        _uiState.value = UsuarioFormUiState(
            esNuevo = false, esPropio = esPropio, usuario = u.usuario, nombre = u.nombre,
            rol = u.rol, telefono = u.telefono, correo = u.correo
        )
    }

    fun onUsuario(v: String) = _uiState.update {
        it.copy(usuario = v, errores = it.errores.copy(usuario = Validadores.usuario(v)), errorGeneral = null)
    }

    fun onNombre(v: String) = _uiState.update { it.copy(nombre = v, errores = it.errores.copy(nombre = Validadores.nombre(v))) }

    fun onRol(r: Rol) = _uiState.update { if (it.esPropio) it else it.copy(rol = r, errores = it.errores.copy(rol = null)) }

    fun onTelefono(v: String) = _uiState.update { it.copy(telefono = v, errores = it.errores.copy(telefono = Validadores.telefono(v))) }

    fun onCorreo(v: String) = _uiState.update { it.copy(correo = v, errores = it.errores.copy(correo = Validadores.correo(v))) }

    fun onClave(v: String) = _uiState.update { it.copy(clave = v, errores = it.errores.copy(clave = validarClave(it.esNuevo, v))) }

    fun onConfirmacion(v: String) = _uiState.update {
        it.copy(confirmacion = v, errores = it.errores.copy(confirmacion = Validadores.confirmacion(it.clave, v)))
    }

    private fun validarClave(esNuevo: Boolean, v: String): String? =
        if (!esNuevo && v.isEmpty()) null else Validadores.clave(v)

    fun validarFormulario(): Boolean {
        val s = _uiState.value
        val cambiaClave = s.esNuevo || s.clave.isNotEmpty()
        val errores = UsuarioFormErrores(
            usuario = if (s.esNuevo) Validadores.usuario(s.usuario) else null,
            nombre = Validadores.nombre(s.nombre),
            rol = Validadores.rol(s.rol),
            telefono = Validadores.telefono(s.telefono),
            correo = Validadores.correo(s.correo),
            clave = validarClave(s.esNuevo, s.clave),
            confirmacion = if (cambiaClave) Validadores.confirmacion(s.clave, s.confirmacion) else null
        )
        _uiState.update { it.copy(errores = errores) }
        return errores == UsuarioFormErrores()
    }

    fun guardar() {
        if (!validarFormulario()) return
        val s = _uiState.value
        val datos = UsuarioRequest(
            usuario = s.usuario.trim(),
            clave = s.clave.ifEmpty { null },
            nombre = s.nombre.trim(),
            rol = (s.rol ?: return).name,
            telefono = s.telefono.trim(),
            correo = s.correo.trim()
        )
        viewModelScope.launch {
            _uiState.update { it.copy(guardando = true, errorGeneral = null) }
            val resultado = if (s.esNuevo) usuarios.registrar(datos) else usuarios.actualizar(datos)
            resultado
                .onSuccess { _uiState.update { it.copy(guardando = false, guardado = true, clave = "", confirmacion = "") } }
                .onFailure { e -> _uiState.update { it.copy(guardando = false, errorGeneral = e.mensaje()) } }
        }
    }
}
