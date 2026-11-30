package com.example.appalertagalpones.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appalertagalpones.data.MonitoreoRepository
import com.example.appalertagalpones.data.UsuariosRepository
import com.example.appalertagalpones.data.model.Rol
import com.example.appalertagalpones.data.model.Usuario
import com.example.appalertagalpones.data.remote.GalponRequest
import com.example.appalertagalpones.data.remote.mensaje
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GalponFormErrores(
    val fundo: String? = null,
    val sector: String? = null,
    val nombre: String? = null,
    val edadDias: String? = null,
    val operario: String? = null,
    val supervisor: String? = null
)

data class GalponFormUiState(
    val id: Int? = null,
    val fundo: String = "",
    val sector: String = "",
    val nombre: String = "",
    val edadDias: String = "",
    val operarioId: String? = null,
    val supervisorId: String? = null,
    val operarios: List<Usuario> = emptyList(),
    val supervisores: List<Usuario> = emptyList(),
    val errores: GalponFormErrores = GalponFormErrores(),
    val guardando: Boolean = false,
    val guardado: Boolean = false,
    val errorGeneral: String? = null
) {
    val esNuevo: Boolean get() = id == null
}

// formulario de galpón: crear (post) o editar (put)
// operarios y supervisores salen de ms-usuarios
class GalponFormViewModel(
    private val repositorio: MonitoreoRepository,
    private val usuarios: UsuariosRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(GalponFormUiState())
    val uiState: StateFlow<GalponFormUiState> = _uiState.asStateFlow()

    // llamar antes de abrir el formulario vacío
    fun prepararNuevo() {
        _uiState.value = GalponFormUiState()
        cargarResponsables()
    }

    // llamar antes de abrir el formulario con los datos cargados
    fun prepararEdicion(id: Int) {
        _uiState.value = GalponFormUiState(id = id)
        viewModelScope.launch {
            val g = repositorio.obtenerGalpon(id) ?: return@launch
            _uiState.update {
                it.copy(
                    fundo = g.fundo, sector = g.sector, nombre = g.nombre, edadDias = g.edadDias.toString(),
                    operarioId = g.operarioId, supervisorId = g.supervisorId
                )
            }
        }
        cargarResponsables()
    }

    private fun cargarResponsables() {
        viewModelScope.launch {
            val operarios = usuarios.listarPorRol(Rol.OPERARIO)
            val supervisores = usuarios.listarPorRol(Rol.SUPERVISOR)
            val error = (operarios.exceptionOrNull() ?: supervisores.exceptionOrNull())?.mensaje()
            _uiState.update {
                it.copy(
                    operarios = operarios.getOrDefault(emptyList()),
                    supervisores = supervisores.getOrDefault(emptyList()),
                    errorGeneral = error?.let { e -> "No se pudieron cargar los responsables: $e" }
                )
            }
        }
    }

    fun onFundo(v: String) = _uiState.update {
        it.copy(fundo = v, errores = it.errores.copy(fundo = Validadores.textoObligatorio(v, "el fundo", 80)))
    }

    fun onSector(v: String) = _uiState.update {
        it.copy(sector = v, errores = it.errores.copy(sector = Validadores.textoObligatorio(v, "el sector")))
    }

    fun onNombre(v: String) = _uiState.update {
        it.copy(nombre = v, errores = it.errores.copy(nombre = Validadores.textoObligatorio(v, "el nombre")))
    }

    fun onEdadDias(v: String) = _uiState.update {
        it.copy(edadDias = v, errores = it.errores.copy(edadDias = Validadores.edadDias(v)))
    }

    fun onOperario(u: Usuario) = _uiState.update {
        it.copy(operarioId = u.usuario, errores = it.errores.copy(operario = null))
    }

    fun onSupervisor(u: Usuario) = _uiState.update {
        it.copy(supervisorId = u.usuario, errores = it.errores.copy(supervisor = null))
    }

    fun validarFormulario(): Boolean {
        val s = _uiState.value
        val errores = GalponFormErrores(
            fundo = Validadores.textoObligatorio(s.fundo, "el fundo", 80),
            sector = Validadores.textoObligatorio(s.sector, "el sector"),
            nombre = Validadores.textoObligatorio(s.nombre, "el nombre"),
            edadDias = Validadores.edadDias(s.edadDias),
            operario = Validadores.responsable(s.operarioId, "operario"),
            supervisor = Validadores.responsable(s.supervisorId, "supervisor")
        )
        _uiState.update { it.copy(errores = errores) }
        return errores == GalponFormErrores()
    }

    fun guardar() {
        if (!validarFormulario()) return
        val s = _uiState.value
        val datos = GalponRequest(
            fundo = s.fundo.trim(),
            sector = s.sector.trim(),
            nombre = s.nombre.trim(),
            edadDias = s.edadDias.trim().toInt(),
            operarioId = s.operarioId ?: return,
            supervisorId = s.supervisorId ?: return
        )
        viewModelScope.launch {
            _uiState.update { it.copy(guardando = true, errorGeneral = null) }
            val id = s.id
            val resultado = if (id == null) repositorio.crearGalpon(datos).map { }
            else repositorio.actualizarGalpon(id, datos)
            resultado
                .onSuccess { _uiState.update { it.copy(guardando = false, guardado = true) } }
                .onFailure { e -> _uiState.update { it.copy(guardando = false, errorGeneral = e.mensaje()) } }
        }
    }
}
