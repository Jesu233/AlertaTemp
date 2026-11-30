package com.example.appalertagalpones.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appalertagalpones.data.ClimaRepository
import com.example.appalertagalpones.data.PreferenciasRepository
import com.example.appalertagalpones.data.model.AvisoClima
import com.example.appalertagalpones.data.model.ClimaExterior
import com.example.appalertagalpones.data.model.InterpretadorClima
import com.example.appalertagalpones.data.remote.ApiConfig
import com.example.appalertagalpones.data.remote.mensaje
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ClimaUiState(
    val zona: String = ApiConfig.ZONA_FUNDOS,
    val cargando: Boolean = false,
    val clima: ClimaExterior? = null,
    val aviso: AvisoClima? = null,
    val error: String? = null
)

// tarjeta del clima del panel (open-meteo)
class ClimaViewModel(
    private val clima: ClimaRepository,
    private val preferencias: PreferenciasRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ClimaUiState())
    val uiState: StateFlow<ClimaUiState> = _uiState.asStateFlow()

    fun cargar() {
        if (_uiState.value.cargando) return
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null) }
            val umbrales = preferencias.umbrales.first()
            clima.climaActual()
                .onSuccess { c ->
                    _uiState.update {
                        it.copy(cargando = false, clima = c, aviso = InterpretadorClima.aviso(c, umbrales))
                    }
                }
                .onFailure { e -> _uiState.update { it.copy(cargando = false, error = e.mensaje()) } }
        }
    }
}
