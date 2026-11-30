package com.example.appalertagalpones

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.example.appalertagalpones.util.Notificador
import com.example.appalertagalpones.data.AppDatabase
import com.example.appalertagalpones.data.ClimaRepository
import com.example.appalertagalpones.data.FotoStorage
import com.example.appalertagalpones.data.MonitoreoRepository
import com.example.appalertagalpones.data.PreferenciasRepository
import com.example.appalertagalpones.data.UsuariosRepository
import com.example.appalertagalpones.data.remote.RetrofitClient
import com.example.appalertagalpones.data.remote.RetrofitMonitoreoApi
import com.example.appalertagalpones.ui.navigation.AppNavigation
import com.example.appalertagalpones.ui.theme.AlertaTheme
import com.example.appalertagalpones.ui.viewmodel.AppViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // acá se arma todo: base de datos, repos y la fábrica de viewmodels
        val database = AppDatabase.getDatabase(this)
        val preferencias = PreferenciasRepository(applicationContext)
        // datos desde ms-monitoreo y ms-usuarios
        // sin backend: cambiar RetrofitMonitoreoApi(...) por FakeMonitoreoApi()
        val repositorio = MonitoreoRepository(
            database.monitoreoDao(),
            RetrofitMonitoreoApi(RetrofitClient.monitoreo),
            preferencias
        )
        val usuarios = UsuariosRepository(RetrofitClient.usuarios)
        // api externa (open-meteo) para el clima del panel, no pasa por los microservicios
        val clima = ClimaRepository(RetrofitClient.openMeteo)
        val factory = AppViewModelFactory(
            repositorio = repositorio,
            preferencias = preferencias,
            usuarios = usuarios,
            clima = clima,
            fotos = FotoStorage(applicationContext),
            notificador = Notificador(applicationContext)
        )

        setContent {
            AlertaTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    AppNavigation(factory)
                }
            }
        }
    }
}
