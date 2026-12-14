package com.example.appalertagalpones.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appalertagalpones.data.PreferenciasRepository
import com.example.appalertagalpones.data.UsuariosRepository
import com.example.appalertagalpones.data.model.Usuario
import com.example.appalertagalpones.data.remote.PerfilRequest
import com.example.appalertagalpones.data.remote.mensaje
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PerfilErrores(val nombre: String? = null, val telefono: String? = null, val correo: String? = null)

data class ClaveErrores(val actual: String? = null, val nueva: String? = null, val confirmacion: String? = null)

data class PerfilUiState(
    val usuario: Usuario? = null,
    // edición de datos
    val editando: Boolean = false,
    val nombre: String = "",
    val telefono: String = "",
    val correo: String = "",
    val errores: PerfilErrores = PerfilErrores(),
    val guardando: Boolean = false,
    // cambio de contraseña (diálogo)
    val dialogoClave: Boolean = false,
    val claveActual: String = "",
    val claveNueva: String = "",
    val confirmacion: String = "",
    val erroresClave: ClaveErrores = ClaveErrores(),
    val cambiandoClave: Boolean = false,
    val errorClave: String? = null,
    // avisos para el toast
    val mensaje: String? = null
)

// modificación de perfil: cada usuario cambia su nombre, teléfono, correo y contraseña
// rol y usuario no se tocan desde acá (eso lo hace el administrador)
class PerfilViewModel(
    private val usuarios: UsuariosRepository,
    private val preferencias: PreferenciasRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PerfilUiState())
    val uiState: StateFlow<PerfilUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencias.usuario.collect { u -> _uiState.update { it.copy(usuario = u) } }
        }
    }

    // ---------- datos del perfil ----------

    fun editar() = _uiState.update { s ->
        val u = s.usuario ?: return@update s
        s.copy(editando = true, nombre = u.nombre, telefono = u.telefono, correo = u.correo, errores = PerfilErrores())
    }

    fun cancelarEdicion() = _uiState.update { it.copy(editando = false, errores = PerfilErrores()) }

    fun onNombre(v: String) = _uiState.update { it.copy(nombre = v, errores = it.errores.copy(nombre = Validadores.nombre(v))) }

    fun onTelefono(v: String) = _uiState.update { it.copy(telefono = v, errores = it.errores.copy(telefono = Validadores.telefono(v))) }

    fun onCorreo(v: String) = _uiState.update { it.copy(correo = v, errores = it.errores.copy(correo = Validadores.correo(v))) }

    fun validarPerfil(): Boolean {
        val s = _uiState.value
        val errores = PerfilErrores(Validadores.nombre(s.nombre), Validadores.telefono(s.telefono), Validadores.correo(s.correo))
        _uiState.update { it.copy(errores = errores) }
        return errores == PerfilErrores()
    }

    // put /api/usuarios/{usuario}/perfil y después se actualiza la sesión guardada
    fun guardarPerfil() {
        val u = _uiState.value.usuario ?: return
        if (!validarPerfil()) return
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(guardando = true) }
            usuarios.actualizarPerfil(u.usuario, PerfilRequest(s.nombre.trim(), s.telefono.trim(), s.correo.trim()))
                .onSuccess { nuevo ->
                    preferencias.actualizarUsuario(nuevo)
                    _uiState.update { it.copy(usuario = nuevo, guardando = false, editando = false, mensaje = "Perfil actualizado") }
                }
                .onFailure { e -> _uiState.update { it.copy(guardando = false, mensaje = e.mensaje()) } }
        }
    }

    // ---------- cambio de contraseña ----------

    fun abrirCambioClave() = _uiState.update {
        it.copy(dialogoClave = true, claveActual = "", claveNueva = "", confirmacion = "", erroresClave = ClaveErrores(), errorClave = null)
    }

    fun cerrarCambioClave() = _uiState.update { it.copy(dialogoClave = false) }

    fun onClaveActual(v: String) = _uiState.update {
        it.copy(claveActual = v, erroresClave = it.erroresClave.copy(actual = claveActualError(v)), errorClave = null)
    }

    fun onClaveNueva(v: String) = _uiState.update {
        it.copy(claveNueva = v, erroresClave = it.erroresClave.copy(nueva = claveNuevaError(it.claveActual, v)))
    }

    fun onConfirmacion(v: String) = _uiState.update {
        it.copy(confirmacion = v, erroresClave = it.erroresClave.copy(confirmacion = Validadores.confirmacion(it.claveNueva, v)))
    }

    private fun claveActualError(v: String) = if (v.isBlank()) "Ingresa tu contraseña actual" else null

    private fun claveNuevaError(actual: String, nueva: String): String? =
        Validadores.clave(nueva) ?: if (nueva == actual) "Debe ser distinta a la actual" else null

    fun validarClave(): Boolean {
        val s = _uiState.value
        val errores = ClaveErrores(
            claveActualError(s.claveActual),
            claveNuevaError(s.claveActual, s.claveNueva),
            Validadores.confirmacion(s.claveNueva, s.confirmacion)
        )
        _uiState.update { it.copy(erroresClave = errores) }
        return errores == ClaveErrores()
    }

    // put /api/usuarios/{usuario}/clave
    fun cambiarClave() {
        val u = _uiState.value.usuario ?: return
        if (!validarClave()) return
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(cambiandoClave = true, errorClave = null) }
            usuarios.cambiarClave(u.usuario, s.claveActual, s.claveNueva)
                .onSuccess {
                    _uiState.update {
                        it.copy(cambiandoClave = false, dialogoClave = false, claveActual = "", claveNueva = "", confirmacion = "",
                            mensaje = "Contraseña actualizada")
                    }
                }
                .onFailure { e -> _uiState.update { it.copy(cambiandoClave = false, errorClave = e.mensaje()) } }
        }
    }

    fun mensajeMostrado() = _uiState.update { it.copy(mensaje = null) }
}
