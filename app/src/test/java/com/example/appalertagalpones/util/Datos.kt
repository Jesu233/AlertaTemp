package com.example.appalertagalpones.util

import com.example.appalertagalpones.data.model.AccionRegistrada
import com.example.appalertagalpones.data.model.Alerta
import com.example.appalertagalpones.data.model.AtencionAlerta
import com.example.appalertagalpones.data.model.ClimaExterior
import com.example.appalertagalpones.data.model.Estado
import com.example.appalertagalpones.data.model.Galpon
import com.example.appalertagalpones.data.model.HoraPronostico
import com.example.appalertagalpones.data.model.Medicion
import com.example.appalertagalpones.data.model.Rol
import com.example.appalertagalpones.data.model.TipoAccion
import com.example.appalertagalpones.data.model.Usuario
import com.example.appalertagalpones.data.remote.GalponDto
import com.example.appalertagalpones.data.remote.LecturaDto

// datos de prueba para todos los tests
object Datos {

    val operario = Usuario("operario1", "", "Carlos Rojas", Rol.OPERARIO, "+56 9 5555 0101", "carlos@ejemplo.cl")
    val operario2 = Usuario("operario2", "", "Marta Soto", Rol.OPERARIO, "+56 9 5555 0102", "marta@ejemplo.cl")
    val supervisor = Usuario("supervisor1", "", "Andrea Fuentes", Rol.SUPERVISOR, "+56 9 5555 0201", "andrea@ejemplo.cl")
    val jefatura = Usuario("jefatura1", "", "Patricia Vega", Rol.JEFATURA, "+56 9 5555 0301", "patricia@ejemplo.cl")
    val admin = Usuario("admin1", "", "Daniela Muñoz", Rol.ADMINISTRADOR, "+56 9 5555 0401", "daniela@ejemplo.cl")

    fun galpon(
        id: Int,
        estado: Estado = Estado.NORMAL,
        operarioId: String = "operario1",
        supervisorId: String = "supervisor1",
        fundo: String = "Fundo Los Aromos"
    ) = Galpon(
        id = id, fundo = fundo, sector = "Sector A", nombre = "Galpón $id", edadDias = 20,
        operarioId = operarioId, supervisorId = supervisorId,
        temperatura = 26.0, humedad = 60.0, actualizadoMs = 1_000L * id, estado = estado.name
    )

    fun galponDto(id: Int, operarioId: String = "operario1", supervisorId: String = "supervisor1") = GalponDto(
        id = id, fundo = "Fundo Los Aromos", sector = "Sector A", nombre = "Galpón $id", edadDias = 20,
        operarioId = operarioId, supervisorId = supervisorId, temperaturaBase = 26.0
    )

    fun lectura(galponId: Int, temperatura: Double, humedad: Double = 60.0) =
        LecturaDto(galponId, temperatura, humedad, 5_000L)

    fun alerta(
        id: Long,
        galponId: Int,
        tipo: Estado = Estado.CRITICO,
        atencion: AtencionAlerta = AtencionAlerta.PENDIENTE,
        fechaMs: Long = System.currentTimeMillis()
    ) = Alerta(
        id = id, galponId = galponId, galponNombre = "Galpón $galponId", tipo = tipo.name,
        temperatura = 33.0, humedad = 60.0, mensaje = "Temperatura sobre el umbral", fechaMs = fechaMs,
        atencion = atencion.name
    )

    fun accion(id: Long, galponId: Int, usuarioId: String = "operario1", fechaMs: Long = 10_000L) = AccionRegistrada(
        id = id, usuarioId = usuarioId, usuarioNombre = "Usuario $usuarioId", galponId = galponId,
        galponNombre = "Galpón $galponId", tipo = TipoAccion.VENTILACION.name,
        descripcion = "Se abrieron las cortinas laterales", fotoPath = null, fechaMs = fechaMs
    )

    fun medicion(galponId: Int, fechaMs: Long) =
        Medicion(galponId = galponId, temperatura = 27.0, humedad = 60.0, fechaMs = fechaMs, estado = Estado.NORMAL.name)

    fun clima(maxima: Double) = ClimaExterior(
        temperatura = 25.0, humedad = 40.0, viento = 10.0, descripcion = "Despejado", hora = "12:00",
        maximaRestante = maxima, horaMaxima = "15:00",
        proximasHoras = listOf(HoraPronostico("12:00", 25.0, 40.0), HoraPronostico("13:00", 27.0, 38.0))
    )
}
