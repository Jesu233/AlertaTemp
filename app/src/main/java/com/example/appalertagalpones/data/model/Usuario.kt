package com.example.appalertagalpones.data.model

enum class Rol(val etiqueta: String) {
    OPERARIO("Operario"), SUPERVISOR("Supervisor"), JEFATURA("Jefatura"), ADMINISTRADOR("Administrador")
}


data class Usuario(
    val usuario: String,
    val clave: String,
    val nombre: String,
    val rol: Rol,
    val telefono: String,
    val correo: String
)


fun Usuario.puedeVer(g: Galpon): Boolean = when (rol) {
    Rol.OPERARIO -> g.operarioId == usuario
    Rol.SUPERVISOR -> g.supervisorId == usuario
    Rol.JEFATURA, Rol.ADMINISTRADOR -> true
}

// solo operario y supervisor atienden alertas, registran acciones y reciben notificaciones
val Rol.atiendeGalpones: Boolean get() = this == Rol.OPERARIO || this == Rol.SUPERVISOR
