package com.example.appalertagalpones.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appalertagalpones.data.UsuariosRepository
import com.example.appalertagalpones.data.model.Rol
import com.example.appalertagalpones.data.model.Usuario
import com.example.appalertagalpones.data.remote.mensaje
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ContactosUiState(
    val supervisores: List<Usuario> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null
)

// pregunta 8: supervisores desde ms-usuarios (get /api/usuarios?rol=SUPERVISOR)
class ContactosViewModel(private val usuarios: UsuariosRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(ContactosUiState())
    val uiState: StateFlow<ContactosUiState> = _uiState.asStateFlow()

    fun cargar() {
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null) }
            usuarios.listarPorRol(Rol.SUPERVISOR)
                .onSuccess { lista -> _uiState.update { it.copy(supervisores = lista, cargando = false) } }
                .onFailure { e -> _uiState.update { it.copy(cargando = false, error = e.mensaje()) } }
        }
    }
}
