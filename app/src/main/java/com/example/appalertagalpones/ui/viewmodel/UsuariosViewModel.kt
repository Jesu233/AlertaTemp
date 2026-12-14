package com.example.appalertagalpones.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appalertagalpones.data.PreferenciasRepository
import com.example.appalertagalpones.data.UsuariosRepository
import com.example.appalertagalpones.data.model.Rol
import com.example.appalertagalpones.data.model.Usuario
import com.example.appalertagalpones.data.remote.mensaje
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UsuariosUiState(
    val usuarios: List<Usuario> = emptyList(),
    val filtro: Rol? = null,
    val actual: String? = null,
    val cargando: Boolean = false,
    val error: String? = null,
    val mensaje: String? = null
) {
    val visibles: List<Usuario> get() = if (filtro == null) usuarios else usuarios.filter { it.rol == filtro }
}

// pantalla de cuentas del administrador: lista, filtra por rol y elimina
// el registro y la edición van en UsuarioFormViewModel
class UsuariosViewModel(
    private val usuarios: UsuariosRepository,
    private val preferencias: PreferenciasRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(UsuariosUiState())
    val uiState: StateFlow<UsuariosUiState> = _uiState.asStateFlow()

    // get /api/usuarios
    fun cargar() {
        viewModelScope.launch {
            val actual = preferencias.usuario.first()?.usuario
            _uiState.update { it.copy(cargando = true, error = null, actual = actual) }
            usuarios.listarTodos()
                .onSuccess { lista -> _uiState.update { it.copy(usuarios = lista, cargando = false) } }
                .onFailure { e -> _uiState.update { it.copy(cargando = false, error = e.mensaje()) } }
        }
    }

    fun filtrar(rol: Rol?) = _uiState.update { it.copy(filtro = rol) }

    // delete /api/usuarios/{usuario}, ojo: la propia cuenta no se puede borrar
    fun eliminar(u: Usuario) {
        if (u.usuario == _uiState.value.actual) {
            _uiState.update { it.copy(mensaje = "No puedes eliminar tu propia cuenta") }
            return
        }
        viewModelScope.launch {
            usuarios.eliminar(u.usuario)
                .onSuccess {
                    _uiState.update { s ->
                        s.copy(usuarios = s.usuarios.filterNot { it.usuario == u.usuario }, mensaje = "Cuenta de ${u.nombre} eliminada")
                    }
                }
                .onFailure { e -> _uiState.update { it.copy(mensaje = e.mensaje()) } }
        }
    }

    fun mensajeMostrado() = _uiState.update { it.copy(mensaje = null) }
}
