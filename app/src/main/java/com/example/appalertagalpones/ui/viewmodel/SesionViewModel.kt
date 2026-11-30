package com.example.appalertagalpones.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appalertagalpones.data.PreferenciasRepository
import com.example.appalertagalpones.data.UsuariosRepository
import com.example.appalertagalpones.data.model.Usuario
import com.example.appalertagalpones.data.remote.mensaje
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginErrores(val usuario: String? = null, val clave: String? = null)

data class LoginUiState(
    val usuario: String = "",
    val clave: String = "",
    val recordar: Boolean = true,
    val errores: LoginErrores = LoginErrores(),
    val errorGeneral: String? = null,
    val cargando: Boolean = false
)

class SesionViewModel(
    private val preferencias: PreferenciasRepository,
    private val usuarios: UsuariosRepository
) : ViewModel() {

    private val _login = MutableStateFlow(LoginUiState())
    val login: StateFlow<LoginUiState> = _login.asStateFlow()

    private val _usuario = MutableStateFlow<Usuario?>(null)
    val usuario: StateFlow<Usuario?> = _usuario.asStateFlow()

    private val _cargando = MutableStateFlow(true)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    init {
        viewModelScope.launch {
            // sin "mantener sesión" se borra la sesión al abrir la app
            if (!preferencias.recordarSesion.first()) preferencias.cerrarSesion()
            _usuario.value = preferencias.usuario.first()
            _cargando.value = false
            preferencias.usuario.collect { _usuario.value = it }
        }
    }

    fun onUsuario(v: String) = _login.update {
        it.copy(usuario = v, errores = it.errores.copy(usuario = Validadores.usuario(v)), errorGeneral = null)
    }

    fun onClave(v: String) = _login.update {
        it.copy(clave = v, errores = it.errores.copy(clave = Validadores.clave(v)), errorGeneral = null)
    }

    fun onRecordar(v: Boolean) = _login.update { it.copy(recordar = v) }

    fun validarFormulario(): Boolean {
        val s = _login.value
        val errores = LoginErrores(Validadores.usuario(s.usuario), Validadores.clave(s.clave))
        _login.update { it.copy(errores = errores) }
        return errores.usuario == null && errores.clave == null
    }

    fun ingresar() {
        if (!validarFormulario()) return
        val s = _login.value
        viewModelScope.launch {
            _login.update { it.copy(cargando = true, errorGeneral = null) }
            // post /api/usuarios/login
            usuarios.login(s.usuario, s.clave)
                .onSuccess { u ->
                    preferencias.iniciarSesion(u, s.recordar)
                    _login.value = LoginUiState(recordar = s.recordar)
                }
                .onFailure { e ->
                    _login.update { it.copy(cargando = false, errorGeneral = e.mensaje()) }
                }
        }
    }

    fun cerrarSesion() {
        viewModelScope.launch { preferencias.cerrarSesion() }
    }
}
