package com.example.appalertagalpones.ui.navigation

object AppRoutes {
    const val LOGIN = "login"
    const val GALPONES = "galpones"
    const val DETALLE = "detalle"
    const val ACCION = "accion"
    const val GALPON_FORM = "galpon_form"
    const val ALERTAS = "alertas"
    const val PANEL = "panel"
    const val SIMULADOR = "simulador"
    const val CONTACTOS = "contactos"
    const val AJUSTES = "ajustes"
    const val PERFIL = "perfil"
    const val USUARIOS = "usuarios"
    const val USUARIO_FORM = "usuario_form"
    const val RECUPERAR = "recuperar_clave"

    // pantallas principales llevan menú, el resto lleva flecha de volver
    val principales = listOf(GALPONES, ALERTAS, PANEL, SIMULADOR, CONTACTOS, AJUSTES, PERFIL, USUARIOS)

    fun titulo(ruta: String?): String = when (ruta) {
        GALPONES -> "Galpones"
        DETALLE -> "Detalle del galpón"
        ACCION -> "Registrar acción"
        GALPON_FORM -> "Datos del galpón"
        ALERTAS -> "Alertas y eventos"
        PANEL -> "Panel general"
        SIMULADOR -> "Simulador de lecturas"
        CONTACTOS -> "Contactos"
        AJUSTES -> "Umbrales"
        PERFIL -> "Perfil"
        USUARIOS -> "Usuarios"
        USUARIO_FORM -> "Cuenta de usuario"
        else -> "Alerta Galpones"
    }
}
