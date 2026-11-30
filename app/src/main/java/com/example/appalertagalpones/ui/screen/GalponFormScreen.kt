package com.example.appalertagalpones.ui.screen

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.appalertagalpones.ui.components.CampoTexto
import com.example.appalertagalpones.ui.components.SelectorDesplegable
import com.example.appalertagalpones.ui.viewmodel.GalponFormViewModel

// crear o editar galpón (solo jefatura), se guarda en ms-monitoreo
@Composable
fun GalponFormScreen(viewModel: GalponFormViewModel, onGuardado: () -> Unit) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val contexto = LocalContext.current

    LaunchedEffect(estado.guardado) {
        if (estado.guardado) {
            Toast.makeText(contexto, if (estado.esNuevo) "Galpón creado" else "Galpón actualizado", Toast.LENGTH_SHORT).show()
            onGuardado()
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            if (estado.esNuevo) "Nuevo galpón" else "Editar ${estado.nombre}",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        CampoTexto(estado.fundo, viewModel::onFundo, "Fundo", Icons.Default.Home, estado.errores.fundo)
        CampoTexto(estado.sector, viewModel::onSector, "Sector", Icons.Default.Place, estado.errores.sector)
        CampoTexto(estado.nombre, viewModel::onNombre, "Nombre del galpón", Icons.Default.Edit, estado.errores.nombre)
        CampoTexto(
            estado.edadDias, viewModel::onEdadDias, "Edad del lote (días)", Icons.Default.DateRange,
            estado.errores.edadDias, teclado = KeyboardType.Number
        )

        SelectorDesplegable(
            etiqueta = "Operario",
            seleccion = estado.operarios.firstOrNull { it.usuario == estado.operarioId }?.nombre
                ?: estado.operarioId ?: "Selecciona",
            opciones = estado.operarios.map { it.nombre to it },
            onSeleccion = viewModel::onOperario,
            error = estado.errores.operario
        )
        SelectorDesplegable(
            etiqueta = "Supervisor",
            seleccion = estado.supervisores.firstOrNull { it.usuario == estado.supervisorId }?.nombre
                ?: estado.supervisorId ?: "Selecciona",
            opciones = estado.supervisores.map { it.nombre to it },
            onSeleccion = viewModel::onSupervisor,
            error = estado.errores.supervisor
        )

        estado.errorGeneral?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = viewModel::guardar,
            enabled = !estado.guardando,
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            if (estado.guardando) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            } else {
                Text(if (estado.esNuevo) "Crear galpón" else "Guardar cambios")
            }
        }
    }
}
