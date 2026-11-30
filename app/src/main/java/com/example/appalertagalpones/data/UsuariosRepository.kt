package com.example.appalertagalpones.data

import com.example.appalertagalpones.data.model.Rol
import com.example.appalertagalpones.data.model.Usuario
import com.example.appalertagalpones.data.remote.LoginRequest
import com.example.appalertagalpones.data.remote.UsuariosService
import com.example.appalertagalpones.data.remote.llamadaSegura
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

    // get /api/usuarios/{usuario}, null si no existe o no hay red
    suspend fun buscar(id: String?): Usuario? {
        if (id.isNullOrBlank()) return null
        cache[id]?.let { return it }
        return llamadaSegura { service.buscar(id).aModelo() }
            .onSuccess { cache[id] = it }
            .getOrNull()
    }
}
