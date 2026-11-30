package com.example.appalertagalpones.data.remote

// direcciones de los microservicios
// 10.0.2.2 = el pc visto desde el emulador
// celular físico: poner la ip del pc en HOST y en network_security_config.xml
object ApiConfig {
    const val HOST = "10.0.2.2"
    const val URL_USUARIOS = "http://$HOST:8081/"
    const val URL_MONITOREO = "http://$HOST:8082/"

    // api externa del clima (https, sin api key)
    const val URL_OPEN_METEO = "https://api.open-meteo.com/"

    // ubicación para el clima de los fundos (melipilla)
    const val ZONA_FUNDOS = "Melipilla, Región Metropolitana"
    const val LATITUD_FUNDOS = -33.6891
    const val LONGITUD_FUNDOS = -71.2153
}
