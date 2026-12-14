package com.example.appalertagalpones.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appalertagalpones.data.UsuariosRepository
import com.example.appalertagalpones.data.remote.mensaje
import com.example.appalertagalpones.util.Notificador
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PasoRecuperacion { SOLICITAR, RESTABLECER, LISTO }

data class RecuperacionErrores(
    val usuario: String? = null,
    val correo: String? = null,
    val codigo: String? = null,
    val clave: String? = null,
    val confirmacion: String? = null
)

data class RecuperacionUiState(
    val paso: PasoRecuperacion = PasoRecuperacion.SOLICITAR,
    val usuario: String = "",
    val correo: String = "",
    val codigo: String = "",
    val clave: String = "",
    val confirmacion: String = "",
    val errores: RecuperacionErrores = RecuperacionErrores(),
    val enviando: Boolean = false,
    val aviso: String? = null,
    // si no hay permiso de notificaciones el código se muestra en pantalla (modo demo)
    val codigoEnPantalla: String? = null,
    val errorGeneral: String? = null
)

// recuperar contraseña en 2 pasos:
// 1. usuario + correo -> el servidor genera un código (llega como notificación, simulando un sms)
// 2. código + contraseña nueva
class RecuperacionViewModel(
    private val usuarios: UsuariosRepository,
    private val notificador: Notificador
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecuperacionUiState())
    val uiState: StateFlow<RecuperacionUiState> = _uiState.asStateFlow()

    // llamar al abrir la pantalla, por si quedó algo de antes
    fun reiniciar(usuarioLogin: String = "") {
        _uiState.value = RecuperacionUiState(usuario = usuarioLogin.trim())
    }

    fun onUsuario(v: String) = _uiState.update {
        it.copy(usuario = v, errores = it.errores.copy(usuario = Validadores.usuario(v)), errorGeneral = null)
    }

    fun onCorreo(v: String) = _uiState.update {
        it.copy(correo = v, errores = it.errores.copy(correo = Validadores.correo(v)), errorGeneral = null)
    }

    fun onCodigo(v: String) = _uiState.update {
        val limpio = v.filter { c -> c.isDigit() }.take(6)
        it.copy(codigo = limpio, errores = it.errores.copy(codigo = Validadores.codigo(limpio)), errorGeneral = null)
    }

    fun onClave(v: String) = _uiState.update { it.copy(clave = v, errores = it.errores.copy(clave = Validadores.clave(v))) }

    fun onConfirmacion(v: String) = _uiState.update {
        it.copy(confirmacion = v, errores = it.errores.copy(confirmacion = Validadores.confirmacion(it.clave, v)))
    }

    // paso 1: post /api/usuarios/recuperacion/solicitar (también sirve para reenviar)
    fun solicitarCodigo() {
        val s = _uiState.value
        val errores = RecuperacionErrores(usuario = Validadores.usuario(s.usuario), correo = Validadores.correo(s.correo))
        _uiState.update { it.copy(errores = errores) }
        if (errores.usuario != null || errores.correo != null) return

        viewModelScope.launch {
            _uiState.update { it.copy(enviando = true, errorGeneral = null) }
            usuarios.solicitarRecuperacion(s.usuario, s.correo)
                .onSuccess { r ->
                    val notificado = r.codigoSimulado?.let { notificador.codigoRecuperacion(it, r.minutosValidez) } ?: false
                    _uiState.update {
                        it.copy(
                            paso = PasoRecuperacion.RESTABLECER, enviando = false, codigo = "",
                            aviso = if (notificado) "${r.mensaje} Revisa tus notificaciones." else r.mensaje,
                            codigoEnPantalla = if (notificado) null else r.codigoSimulado
                        )
                    }
                }
                .onFailure { e -> _uiState.update { it.copy(enviando = false, errorGeneral = e.mensaje()) } }
        }
    }

    // paso 2: post /api/usuarios/recuperacion/restablecer
    fun restablecer() {
        val s = _uiState.value
        val errores = RecuperacionErrores(
            codigo = Validadores.codigo(s.codigo),
            clave = Validadores.clave(s.clave),
            confirmacion = Validadores.confirmacion(s.clave, s.confirmacion)
        )
        _uiState.update { it.copy(errores = errores) }
        if (errores != RecuperacionErrores()) return

        viewModelScope.launch {
            _uiState.update { it.copy(enviando = true, errorGeneral = null) }
            usuarios.restablecerClave(s.usuario, s.codigo, s.clave)
                .onSuccess {
                    _uiState.update {
                        it.copy(paso = PasoRecuperacion.LISTO, enviando = false, clave = "", confirmacion = "", codigoEnPantalla = null)
                    }
                }
                .onFailure { e -> _uiState.update { it.copy(enviando = false, errorGeneral = e.mensaje()) } }
        }
    }

    // volver al paso 1 para corregir usuario o correo
    fun volverAlInicio() = _uiState.update {
        it.copy(paso = PasoRecuperacion.SOLICITAR, codigo = "", codigoEnPantalla = null, aviso = null, errorGeneral = null)
    }
}
