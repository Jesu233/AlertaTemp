package com.example.appalertagalpones.data

import com.example.appalertagalpones.data.model.Rol
import com.example.appalertagalpones.data.model.Usuario
import com.example.appalertagalpones.data.remote.CambioClaveRequest
import com.example.appalertagalpones.data.remote.ErrorServidor
import com.example.appalertagalpones.data.remote.LoginRequest
import com.example.appalertagalpones.data.remote.PerfilRequest
import com.example.appalertagalpones.data.remote.RestablecerClaveRequest
import com.example.appalertagalpones.data.remote.SolicitudRecuperacionRequest
import com.example.appalertagalpones.data.remote.SolicitudRecuperacionResponse
import com.example.appalertagalpones.data.remote.UsuarioRequest
import com.example.appalertagalpones.data.remote.UsuariosService
import com.example.appalertagalpones.data.remote.llamadaSegura
import com.google.gson.Gson
import retrofit2.HttpException
import java.util.concurrent.ConcurrentHashMap

// todo lo de ms-usuarios (antes era UsuariosDemo)
class UsuariosRepository(private val service: UsuariosService) {

    // caché para no pedir el mismo usuario a cada rato
    private val cache = ConcurrentHashMap<String, Usuario>()

    // post /api/usuarios/login, si da 401 sale "usuario o contraseña incorrectos"
    suspend fun login(usuario: String, clave: String): Result<Usuario> = llamadaSegura {
        service.login(LoginRequest(usuario.trim(), clave)).aModelo().also { cache[it.usuario] = it }
    }

    // get /api/usuarios?rol=...
    suspend fun listarPorRol(rol: Rol): Result<List<Usuario>> = llamadaSegura {
        service.listar(rol.name).map { it.aModelo() }.onEach { cache[it.usuario] = it }
    }

    // get /api/usuarios, todos (pantalla de usuarios del admin)
    suspend fun listarTodos(): Result<List<Usuario>> = llamadaSegura {
        service.listar().map { it.aModelo() }.onEach { cache[it.usuario] = it }
    }

    // get /api/usuarios/{usuario}, null si no existe o no hay red
    suspend fun buscar(id: String?): Usuario? {
        if (id.isNullOrBlank()) return null
        cache[id]?.let { return it }
        return llamadaSegura { service.buscar(id).aModelo() }
            .onSuccess { cache[id] = it }
            .getOrNull()
    }

    // post /api/usuarios, 409 = el nombre de usuario ya está ocupado
    suspend fun registrar(datos: UsuarioRequest): Result<Usuario> =
        llamadaSegura { service.crear(datos).aModelo().also { cache[it.usuario] = it } }
            .conMensaje(409, "Ya existe una cuenta con el usuario ${datos.usuario}")

    // put /api/usuarios/{usuario}, si la clave va null se mantiene
    suspend fun actualizar(datos: UsuarioRequest): Result<Usuario> = llamadaSegura {
        service.actualizar(datos.usuario, datos).aModelo().also { cache[it.usuario] = it }
    }

    // delete /api/usuarios/{usuario}
    suspend fun eliminar(usuario: String): Result<Unit> = llamadaSegura {
        val r = service.eliminar(usuario)
        if (!r.isSuccessful) throw HttpException(r)
        cache.remove(usuario)
        Unit
    }

    // put /api/usuarios/{usuario}/perfil, solo nombre, teléfono y correo
    suspend fun actualizarPerfil(usuario: String, datos: PerfilRequest): Result<Usuario> = llamadaSegura {
        service.actualizarPerfil(usuario, datos).aModelo().also { cache[it.usuario] = it }
    }

    // put /api/usuarios/{usuario}/clave, 403 = la clave actual está mala
    suspend fun cambiarClave(usuario: String, claveActual: String, claveNueva: String): Result<Unit> =
        llamadaSegura {
            val r = service.cambiarClave(usuario, CambioClaveRequest(claveActual, claveNueva))
            if (!r.isSuccessful) throw HttpException(r)
            Unit
        }.conMensaje(403, "La contraseña actual no es correcta")

    // ---------- recuperación de contraseña ----------

    // post /api/usuarios/recuperacion/solicitar, 404 = usuario y correo no calzan
    suspend fun solicitarRecuperacion(usuario: String, correo: String): Result<SolicitudRecuperacionResponse> =
        llamadaSegura { service.solicitarRecuperacion(SolicitudRecuperacionRequest(usuario.trim(), correo.trim())) }
            .conMensaje(404, "No hay ninguna cuenta con ese usuario y correo")

    // post /api/usuarios/recuperacion/restablecer, el 400 trae el motivo (código malo, vencido, sin intentos)
    suspend fun restablecerClave(usuario: String, codigo: String, claveNueva: String): Result<Unit> =
        llamadaSegura {
            val r = service.restablecerClave(RestablecerClaveRequest(usuario.trim(), codigo.trim(), claveNueva))
            if (!r.isSuccessful) throw HttpException(r)
            Unit
        }.conMensajeDelServidor(400)

    // cambia el mensaje genérico por uno que se entienda en esa pantalla
    private fun <T> Result<T>.conMensaje(codigo: Int, mensaje: String): Result<T> {
        val e = exceptionOrNull()
        return if (e is ErrorServidor && e.codigo == codigo) Result.failure(ErrorServidor(mensaje, codigo, e)) else this
    }

    // usa el "error" que manda el microservicio en vez del mensaje genérico
    private fun <T> Result<T>.conMensajeDelServidor(codigo: Int): Result<T> {
        val e = exceptionOrNull() as? ErrorServidor ?: return this
        if (e.codigo != codigo) return this
        val cuerpo = (e.cause as? HttpException)?.response()?.errorBody()?.string()
        val mensaje = runCatching { Gson().fromJson(cuerpo, Map::class.java)?.get("error") as? String }.getOrNull()
        return if (mensaje.isNullOrBlank()) this else Result.failure(ErrorServidor(mensaje, codigo, e))
    }
}
