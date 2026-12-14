package com.example.appalertagalpones.ui.viewmodel

import com.example.appalertagalpones.data.model.Rol

object Validadores {
    fun usuario(v: String): String? = when {
        v.isBlank() -> "Ingresa tu usuario"
        v.trim().length < 4 -> "Mínimo 4 caracteres"
        v.trim().length > 30 -> "Máximo 30 caracteres"
        v.any { it.isWhitespace() } -> "No puede contener espacios"
        else -> null
    }

    fun clave(v: String): String? = when {
        v.isBlank() -> "Ingresa tu contraseña"
        v.length < 8 -> "Mínimo 8 caracteres"
        v.none { it.isDigit() } -> "Debe incluir al menos un número"
        v.none { it.isUpperCase() } -> "Debe incluir una mayúscula"
        else -> null
    }

    fun descripcion(v: String): String? = when {
        v.isBlank() -> "Describe la acción realizada"
        v.trim().length < 10 -> "Mínimo 10 caracteres"
        v.length > 200 -> "Máximo 200 caracteres"
        else -> null
    }

    fun numero(v: String, min: Double, max: Double, unidad: String): String? {
        val n = v.trim().replace(',', '.').toDoubleOrNull() ?: return "Ingresa un número válido"
        return if (n < min || n > max) "Debe estar entre ${min.toInt()} y ${max.toInt()} $unidad" else null
    }

    fun temperatura(v: String) = numero(v, 10.0, 50.0, "°C")
    fun humedad(v: String) = numero(v, 20.0, 100.0, "%")

    // textos del formulario de galpón (fundo, sector, nombre)
    fun textoObligatorio(v: String, campo: String, max: Int = 40): String? = when {
        v.isBlank() -> "Ingresa $campo"
        v.trim().length < 2 -> "Mínimo 2 caracteres"
        v.trim().length > max -> "Máximo $max caracteres"
        else -> null
    }

    // edad del lote: 0 a 70 días, igual que en el backend
    fun edadDias(v: String): String? {
        val n = v.trim().toIntOrNull() ?: return "Ingresa un número entero de días"
        return if (n < 0 || n > 70) "Debe estar entre 0 y 70 días" else null
    }

    fun responsable(id: String?, rol: String): String? = if (id.isNullOrBlank()) "Selecciona el $rol" else null

    // ---------- cuentas de usuario (registro, edición y perfil) ----------

    fun nombre(v: String): String? = textoObligatorio(v, "el nombre", 80)

    // acepta "+56 9 5555 0101", con guiones o sin espacios
    fun telefono(v: String): String? = when {
        v.isBlank() -> "Ingresa el teléfono"
        v.any { !it.isDigit() && it !in "+ -" } -> "Solo números, espacios, + y -"
        v.count { it.isDigit() } < 8 -> "Mínimo 8 dígitos"
        v.trim().length > 20 -> "Máximo 20 caracteres"
        else -> null
    }

    private val formatoCorreo = Regex("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")

    fun correo(v: String): String? = when {
        v.isBlank() -> "Ingresa el correo"
        v.trim().length > 100 -> "Máximo 100 caracteres"
        !formatoCorreo.matches(v.trim()) -> "Correo no válido (ej: nombre@empresa.cl)"
        else -> null
    }

    fun codigo(v: String): String? = when {
        v.isBlank() -> "Ingresa el código"
        v.trim().length != 6 || v.trim().any { !it.isDigit() } -> "El código tiene 6 dígitos"
        else -> null
    }

    fun rol(r: Rol?): String? = if (r == null) "Selecciona el rol" else null

    fun confirmacion(clave: String, repetida: String): String? = when {
        repetida.isBlank() -> "Repite la contraseña"
        repetida != clave -> "Las contraseñas no coinciden"
        else -> null
    }

    fun coherencia(advertencia: Double, critico: Double, nombre: String): String? =
        if (critico <= advertencia) "El umbral crítico de $nombre debe ser mayor al de advertencia" else null
}

fun String.aDouble(): Double? = trim().replace(',', '.').toDoubleOrNull()
