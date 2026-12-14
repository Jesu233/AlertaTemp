package com.example.appalertagalpones.data.remote

import com.example.appalertagalpones.data.model.Rol
import com.example.appalertagalpones.data.model.Usuario

// json que va y viene de los microservicios
// Medicion, Alerta y AccionRegistrada se mandan tal cual porque calzan con el backend

// ---------- ms-usuarios ----------

data class LoginRequest(val usuario: String, val clave: String)

// el backend nunca manda la clave
data class UsuarioDto(
    val usuario: String,
    val nombre: String,
    val rol: String,
    val telefono: String,
    val correo: String
) {
    fun aModelo(): Usuario = Usuario(
        usuario = usuario,
        clave = "",
        nombre = nombre,
        rol = Rol.valueOf(rol),
        telefono = telefono,
        correo = correo
    )
}

// body de post /api/usuarios (registro) y put /api/usuarios/{usuario} (edición del admin)
// clave null = no se cambia (gson no manda los null)
data class UsuarioRequest(
    val usuario: String,
    val clave: String?,
    val nombre: String,
    val rol: String,
    val telefono: String,
    val correo: String
)

// put /api/usuarios/{usuario}/perfil
data class PerfilRequest(val nombre: String, val telefono: String, val correo: String)

// put /api/usuarios/{usuario}/clave
data class CambioClaveRequest(val claveActual: String, val claveNueva: String)

// recuperación de contraseña (desde el login, sin sesión)
data class SolicitudRecuperacionRequest(val usuario: String, val correo: String)

// ojo: codigoSimulado es solo para la demo, la app lo muestra como notificación (como si fuera un sms)
data class SolicitudRecuperacionResponse(val mensaje: String, val minutosValidez: Int, val codigoSimulado: String?)

data class RestablecerClaveRequest(val usuario: String, val codigo: String, val claveNueva: String)

// ---------- ms-monitoreo ----------

// body de post/put /api/galpones, si temperaturaBase va null el backend usa 26 °c o deja la que estaba
data class GalponRequest(
    val fundo: String,
    val sector: String,
    val nombre: String,
    val edadDias: Int,
    val operarioId: String,
    val supervisorId: String,
    val temperaturaBase: Double? = null
)

data class SimulacionRequest(val temperatura: Double, val humedad: Double)

data class AtencionRequest(val atencion: String)
