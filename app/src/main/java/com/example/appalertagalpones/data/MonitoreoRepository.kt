package com.example.appalertagalpones.data

import com.example.appalertagalpones.data.model.AccionRegistrada
import com.example.appalertagalpones.data.model.Alerta
import com.example.appalertagalpones.data.model.AtencionAlerta
import com.example.appalertagalpones.data.model.Estado
import com.example.appalertagalpones.data.model.EvaluadorEstado
import com.example.appalertagalpones.data.model.Galpon
import com.example.appalertagalpones.data.model.Medicion
import com.example.appalertagalpones.data.remote.GalponRequest
import com.example.appalertagalpones.data.remote.MonitoreoApi
import com.example.appalertagalpones.data.remote.llamadaSegura
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

// la ui lee de room (sirve sin conexión)
// lo que se escribe va primero a ms-monitoreo y después a room
class MonitoreoRepository(
    private val dao: MonitoreoDao,
    private val api: MonitoreoApi,
    private val preferencias: PreferenciasRepository
) {
    val galpones: Flow<List<Galpon>> = dao.observarGalpones()
    val alertas: Flow<List<Alerta>> = dao.observarAlertas()
    val todasLasAcciones: Flow<List<AccionRegistrada>> = dao.observarAcciones()

    private val _alertasNuevas = MutableSharedFlow<Alerta>(extraBufferCapacity = 32)
    val alertasNuevas: SharedFlow<Alerta> = _alertasNuevas.asSharedFlow()

    fun galpon(id: Int): Flow<Galpon?> = dao.observarGalpon(id)
    fun mediciones(id: Int, desdeMs: Long): Flow<List<Medicion>> = dao.observarMediciones(id, desdeMs)
    fun accionesDe(id: Int): Flow<List<AccionRegistrada>> = dao.observarAccionesDeGalpon(id)
    suspend fun obtenerGalpon(id: Int): Galpon? = dao.obtenerGalpon(id)

    // ---------- alertas ----------

    // put /api/alertas/{id}/atencion
    suspend fun actualizarAtencion(id: Long, atencion: AtencionAlerta): Result<Unit> = llamadaSegura {
        api.cambiarAtencion(id, atencion)
        dao.actualizarAtencion(id, atencion.name)
    }

    // ---------- acciones ----------

    // post /api/acciones, ojo que deja atendidas las alertas del galpón
    suspend fun registrarAccion(accion: AccionRegistrada): Result<Unit> = llamadaSegura {
        val guardada = api.registrarAccion(accion)
        dao.guardarAcciones(listOf(guardada))
        dao.atenderAlertasDeGalpon(accion.galponId)
    }

    // ---------- galpones (crud) ----------

    suspend fun crearGalpon(datos: GalponRequest): Result<Int> = llamadaSegura {
        api.crearGalpon(datos).id
    }.also { if (it.isSuccess) sincronizar(sinFallos = true) }

    suspend fun actualizarGalpon(id: Int, datos: GalponRequest): Result<Unit> = llamadaSegura {
        api.actualizarGalpon(id, datos)
        Unit
    }.also { if (it.isSuccess) sincronizar(sinFallos = true) }

    // delete /api/galpones/{id}, el servidor borra su historial y acá limpiamos room
    suspend fun eliminarGalpon(id: Int): Result<Unit> = llamadaSegura {
        api.eliminarGalpon(id)
        dao.eliminarAccionesDeGalpon(id)
        dao.eliminarAlertasDeGalpon(id)
        dao.eliminarMedicionesDeGalpon(id)
        dao.eliminarGalpon(id)
    }

    // ---------- simulador ----------

    // pregunta 5: valores falsos para forzar alertas
    suspend fun simular(galponId: Int, temperatura: Double, humedad: Double): Result<List<Alerta>> =
        llamadaSegura { api.simular(galponId, temperatura, humedad) }
            .fold(onSuccess = { sincronizar(sinFallos = true) }, onFailure = { Result.failure(it) })

    suspend fun restablecerSimulacion(galponId: Int): Result<List<Alerta>> =
        llamadaSegura { api.restablecer(galponId) }
            .fold(onSuccess = { sincronizar(sinFallos = true) }, onFailure = { Result.failure(it) })

    // ---------- sincronización ----------

    // pregunta 10: una medición por galpón en cada sync
    // 1. trae galpones y lecturas
    // 2. calcula el estado, guarda la medición y crea alerta solo si cambió a advertencia o crítico
    // 3. copia alertas y acciones del servidor a room (para ver las de otros usuarios)
    suspend fun sincronizar(sinFallos: Boolean = false): Result<List<Alerta>> = withContext(Dispatchers.IO) {
        llamadaSegura {
            val umbrales = preferencias.umbrales.first()
            val info = api.galpones().associateBy { it.id }
            dao.eliminarGalponesExcepto(info.keys.toList())

            val nuevas = mutableListOf<Alerta>()
            for (l in api.lecturas(sinFallos)) {
                val g = info[l.galponId] ?: continue
                val evaluacion = EvaluadorEstado.evaluar(l.temperatura, l.humedad, umbrales)
                val estado = evaluacion.estado
                val anterior = dao.obtenerGalpon(g.id)?.estado
                dao.guardarGalpon(
                    Galpon(
                        id = g.id, fundo = g.fundo, sector = g.sector, nombre = g.nombre, edadDias = g.edadDias,
                        operarioId = g.operarioId, supervisorId = g.supervisorId,
                        temperatura = l.temperatura, humedad = l.humedad,
                        actualizadoMs = l.timestamp, estado = estado.name
                    )
                )
                val medicion = Medicion(
                    galponId = g.id, temperatura = l.temperatura, humedad = l.humedad,
                    fechaMs = l.timestamp, estado = estado.name
                )
                api.registrarMedicion(medicion)
                dao.insertarMedicion(medicion)

                if (estado != Estado.NORMAL && anterior != estado.name) {
                    val creada = api.crearAlerta(
                        Alerta(
                            galponId = g.id,
                            galponNombre = "${g.nombre} · ${g.fundo} (${g.sector})",
                            tipo = estado.name,
                            temperatura = l.temperatura,
                            humedad = l.humedad,
                            mensaje = evaluacion.motivo,
                            fechaMs = l.timestamp
                        )
                    )
                    dao.guardarAlertas(listOf(creada))
                    nuevas += creada
                    _alertasNuevas.tryEmit(creada)
                }
            }

            val alertasRemotas = api.alertas()
            dao.eliminarAlertasExcepto(alertasRemotas.map { it.id })
            dao.guardarAlertas(alertasRemotas)

            val accionesRemotas = api.acciones()
            dao.eliminarAccionesExcepto(accionesRemotas.map { it.id })
            dao.guardarAcciones(accionesRemotas)

            nuevas.toList()
        }
    }
}
