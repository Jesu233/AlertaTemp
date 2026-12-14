package com.example.appalertagalpones.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.appalertagalpones.util.Notificador
import com.example.appalertagalpones.data.ClimaRepository
import com.example.appalertagalpones.data.FotoStorage
import com.example.appalertagalpones.data.MonitoreoRepository
import com.example.appalertagalpones.data.PreferenciasRepository
import com.example.appalertagalpones.data.UsuariosRepository

// fábrica de viewmodels con sus dependencias
class AppViewModelFactory(
    private val repositorio: MonitoreoRepository,
    private val preferencias: PreferenciasRepository,
    private val usuarios: UsuariosRepository,
    private val clima: ClimaRepository,
    private val fotos: FotoStorage,
    private val notificador: Notificador
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val vm: ViewModel = when {
            modelClass.isAssignableFrom(SesionViewModel::class.java) -> SesionViewModel(preferencias, usuarios)
            modelClass.isAssignableFrom(GalponesViewModel::class.java) -> GalponesViewModel(repositorio, preferencias, notificador)
            modelClass.isAssignableFrom(AlertasViewModel::class.java) -> AlertasViewModel(repositorio, preferencias)
            modelClass.isAssignableFrom(DetalleViewModel::class.java) -> DetalleViewModel(repositorio, preferencias, usuarios)
            modelClass.isAssignableFrom(AccionViewModel::class.java) -> AccionViewModel(repositorio, preferencias, fotos)
            modelClass.isAssignableFrom(SimuladorViewModel::class.java) -> SimuladorViewModel(repositorio, preferencias)
            modelClass.isAssignableFrom(AjustesViewModel::class.java) -> AjustesViewModel(preferencias)
            modelClass.isAssignableFrom(PanelViewModel::class.java) -> PanelViewModel(repositorio, preferencias)
            modelClass.isAssignableFrom(ClimaViewModel::class.java) -> ClimaViewModel(clima, preferencias)
            modelClass.isAssignableFrom(ContactosViewModel::class.java) -> ContactosViewModel(usuarios)
            modelClass.isAssignableFrom(GalponFormViewModel::class.java) -> GalponFormViewModel(repositorio, usuarios)
            modelClass.isAssignableFrom(UsuariosViewModel::class.java) -> UsuariosViewModel(usuarios, preferencias)
            modelClass.isAssignableFrom(UsuarioFormViewModel::class.java) -> UsuarioFormViewModel(usuarios)
            modelClass.isAssignableFrom(PerfilViewModel::class.java) -> PerfilViewModel(usuarios, preferencias)
            modelClass.isAssignableFrom(RecuperacionViewModel::class.java) -> RecuperacionViewModel(usuarios, notificador)
            else -> throw IllegalArgumentException("ViewModel desconocido")
        }
        return vm as T
    }
}
