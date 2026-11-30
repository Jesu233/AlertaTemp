package com.example.appalertagalpones.data.remote

import com.example.appalertagalpones.data.model.AccionRegistrada
import com.example.appalertagalpones.data.model.Alerta
import com.example.appalertagalpones.data.model.AtencionAlerta
import com.example.appalertagalpones.data.model.Medicion
import kotlinx.coroutines.delay
import retrofit2.HttpException
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

data class GalponDto(
    val id: Int,
    val fundo: String,
    val sector: String,
    val nombre: String,
    val edadDias: Int,
    val operarioId: String,
    val supervisorId: String,
    val temperaturaBase: Double? = null
)

data class LecturaDto(val galponId: Int, val temperatura: Double, val humedad: Double, val timestamp: Long)

// lo que usa MonitoreoRepository
// RetrofitMonitoreoApi = ms-monitoreo de verdad
// FakeMonitoreoApi = datos en memoria para tests o trabajar sin backend
interface MonitoreoApi {
    suspend fun galpones(): List<GalponDto>
    suspend fun lecturas(sinFallos: Boolean = false): List<LecturaDto>

    suspend fun simular(galponId: Int, temperatura: Double, humedad: Double)
    suspend fun restablecer(galponId: Int)

    suspend fun crearGalpon(galpon: GalponRequest): GalponDto
    suspend fun actualizarGalpon(id: Int, galpon: GalponRequest): GalponDto
    suspend fun eliminarGalpon(id: Int)

    suspend fun registrarMedicion(medicion: Medicion)

    suspend fun alertas(): List<Alerta>
    suspend fun crearAlerta(alerta: Alerta): Alerta
    suspend fun cambiarAtencion(id: Long, atencion: AtencionAlerta)

    suspend fun acciones(): List<AccionRegistrada>
    suspend fun registrarAccion(accion: AccionRegistrada): AccionRegistrada
}

// la real: cada método es una llamada a ms-monitoreo
class RetrofitMonitoreoApi(private val service: MonitoreoService) : MonitoreoApi {

    override suspend fun galpones(): List<GalponDto> = service.galpones()

    override suspend fun lecturas(sinFallos: Boolean): List<LecturaDto> = service.lecturas()

    override suspend fun simular(galponId: Int, temperatura: Double, humedad: Double) {
        service.simular(galponId, SimulacionRequest(temperatura, humedad))
    }

    override suspend fun restablecer(galponId: Int) {
        service.restablecer(galponId)
    }

    override suspend fun crearGalpon(galpon: GalponRequest): GalponDto = service.crearGalpon(galpon)

    override suspend fun actualizarGalpon(id: Int, galpon: GalponRequest): GalponDto =
        service.actualizarGalpon(id, galpon)

    override suspend fun eliminarGalpon(id: Int) {
        val r = service.eliminarGalpon(id)
        if (!r.isSuccessful) throw HttpException(r)
    }

    override suspend fun registrarMedicion(medicion: Medicion) {
        service.registrarMedicion(medicion)
    }

    override suspend fun alertas(): List<Alerta> = service.alertas()

    override suspend fun crearAlerta(alerta: Alerta): Alerta = service.crearAlerta(alerta)

    override suspend fun cambiarAtencion(id: Long, atencion: AtencionAlerta) {
        service.cambiarAtencion(id, AtencionRequest(atencion.name))
    }

    override suspend fun acciones(): List<AccionRegistrada> = service.acciones()

    override suspend fun registrarAccion(accion: AccionRegistrada): AccionRegistrada = service.registrarAccion(accion)
}

// versión en memoria (la de la ev 2), sirve para tests sin red
class FakeMonitoreoApi : MonitoreoApi {
    private val catalogo = mutableListOf(
        GalponDto(1, "Fundo Los Aromos", "Sector A", "Galpón 1", 12, "operario1", "supervisor1", 26.0),
        GalponDto(2, "Fundo Los Aromos", "Sector A", "Galpón 2", 21, "operario1", "supervisor1", 27.0),
        GalponDto(3, "Fundo Los Aromos", "Sector B", "Galpón 3", 28, "operario2", "supervisor1", 25.5),
        GalponDto(4, "Fundo Los Aromos", "Sector B", "Galpón 4", 35, "operario2", "supervisor1", 24.5),
        GalponDto(5, "Fundo El Peumo", "Sector A", "Galpón 5", 18, "operario3", "supervisor2", 27.5),
        GalponDto(6, "Fundo El Peumo", "Sector A", "Galpón 6", 30, "operario3", "supervisor2", 25.0)
    )
    private val manual = ConcurrentHashMap<Int, Pair<Double, Double>>()
    private val alertas = mutableListOf<Alerta>()
    private val acciones = mutableListOf<AccionRegistrada>()
    private var siguienteGalpon = 7
    private var siguienteAlerta = 1L
    private var siguienteAccion = 1L

    // en true las lecturas fallan el 10 % de las veces, para simular que se cae la red
    var fallosAleatorios: Boolean = true

    override suspend fun galpones(): List<GalponDto> {
        delay(250)
        return catalogo.toList()
    }

    override suspend fun lecturas(sinFallos: Boolean): List<LecturaDto> {
        delay(400)
        if (fallosAleatorios && !sinFallos && Random.nextInt(100) < 10) throw IOException("Sin conexión (simulada)")
        val ahora = System.currentTimeMillis()
        return catalogo.map {
            val fijo = manual[it.id]
            LecturaDto(
                galponId = it.id,
                temperatura = fijo?.first ?: ((it.temperaturaBase ?: 26.0) + Random.nextDouble(-1.5, 3.0)).redondear(),
                humedad = fijo?.second ?: Random.nextDouble(50.0, 68.0).redondear(),
                timestamp = ahora
            )
        }
    }

    override suspend fun simular(galponId: Int, temperatura: Double, humedad: Double) {
        manual[galponId] = temperatura to humedad
    }

    override suspend fun restablecer(galponId: Int) {
        manual.remove(galponId)
    }

    override suspend fun crearGalpon(galpon: GalponRequest): GalponDto {
        val nuevo = GalponDto(
            siguienteGalpon++, galpon.fundo, galpon.sector, galpon.nombre, galpon.edadDias,
            galpon.operarioId, galpon.supervisorId, galpon.temperaturaBase ?: 26.0
        )
        catalogo += nuevo
        return nuevo
    }

    override suspend fun actualizarGalpon(id: Int, galpon: GalponRequest): GalponDto {
        val i = catalogo.indexOfFirst { it.id == id }
        if (i < 0) throw IOException("No existe el galpón $id")
        val actualizado = GalponDto(
            id, galpon.fundo, galpon.sector, galpon.nombre, galpon.edadDias,
            galpon.operarioId, galpon.supervisorId, galpon.temperaturaBase ?: catalogo[i].temperaturaBase
        )
        catalogo[i] = actualizado
        return actualizado
    }

    override suspend fun eliminarGalpon(id: Int) {
        catalogo.removeAll { it.id == id }
        alertas.removeAll { it.galponId == id }
        acciones.removeAll { it.galponId == id }
        manual.remove(id)
    }

    override suspend fun registrarMedicion(medicion: Medicion) = Unit

    override suspend fun alertas(): List<Alerta> = alertas.sortedByDescending { it.fechaMs }

    override suspend fun crearAlerta(alerta: Alerta): Alerta {
        val creada = alerta.copy(id = siguienteAlerta++)
        alertas += creada
        return creada
    }

    override suspend fun cambiarAtencion(id: Long, atencion: AtencionAlerta) {
        val i = alertas.indexOfFirst { it.id == id }
        if (i >= 0) alertas[i] = alertas[i].copy(atencion = atencion.name)
    }

    override suspend fun acciones(): List<AccionRegistrada> = acciones.sortedByDescending { it.fechaMs }

    override suspend fun registrarAccion(accion: AccionRegistrada): AccionRegistrada {
        val creada = accion.copy(id = siguienteAccion++)
        acciones += creada
        alertas.replaceAll { if (it.galponId == accion.galponId) it.copy(atencion = AtencionAlerta.ATENDIDA.name) else it }
        return creada
    }

    private fun Double.redondear() = Math.round(this * 10) / 10.0
}
