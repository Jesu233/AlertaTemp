package com.example.appalertagalpones.data.remote

import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

// error del servidor ya traducido para mostrarlo
class ErrorServidor(mensaje: String, val codigo: Int? = null, causa: Throwable? = null) : Exception(mensaje, causa)

// envolver las llamadas remotas acá para que un error de red no cierre la app
suspend fun <T> llamadaSegura(bloque: suspend () -> T): Result<T> = try {
    Result.success(bloque())
} catch (e: CancellationException) {
    throw e
} catch (e: HttpException) {
    Result.failure(ErrorServidor(mensajeHttp(e.code()), e.code(), e))
} catch (e: IOException) {
    Result.failure(ErrorServidor("No se pudo conectar con el servidor. Revisa que los microservicios estén encendidos.", null, e))
} catch (e: Exception) {
    Result.failure(ErrorServidor("Error inesperado: ${e.message ?: e.javaClass.simpleName}", null, e))
}

fun mensajeHttp(codigo: Int): String = when (codigo) {
    400 -> "Datos inválidos: revisa el formulario"
    401 -> "Usuario o contraseña incorrectos"
    404 -> "El registro ya no existe en el servidor"
    409 -> "El registro ya existe"
    in 500..599 -> "Error interno del servidor ($codigo)"
    else -> "Error del servidor ($codigo)"
}

// mensaje del error para la pantalla
fun Throwable.mensaje(): String = message ?: "Error desconocido"
