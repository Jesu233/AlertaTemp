package com.example.appalertagalpones.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.appalertagalpones.ui.theme.color
import com.example.appalertagalpones.ui.viewmodel.ClimaUiState
import com.example.appalertagalpones.util.grados
import com.example.appalertagalpones.util.porcentaje

// tarjeta del clima (open-meteo), aparte de los datos de los galpones
@Composable
fun ClimaExteriorCard(estado: ClimaUiState, onActualizar: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Cloud, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("Clima exterior", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(estado.zona, style = MaterialTheme.typography.bodySmall)
                }
                if (estado.cargando) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    IconButton(onClick = onActualizar) { Icon(Icons.Default.Refresh, "Actualizar clima") }
                }
            }

            estado.error?.let { error ->
                Text(error, color = MaterialTheme.colorScheme.error)
                OutlinedButton(onClick = onActualizar) { Text("Reintentar") }
            }

            estado.clima?.let { c ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Thermostat, null, Modifier.size(28.dp))
                    Text(c.temperatura.grados(), fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(c.descripcion, fontWeight = FontWeight.Medium)
                        Text("Medido a las ${c.hora}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.WaterDrop, null, Modifier.size(16.dp))
                        Text(" ${c.humedad.porcentaje()}")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Air, null, Modifier.size(16.dp))
                        Text(" ${"%.0f".format(c.viento)} km/h")
                    }
                    Text("Máx. hoy: ${c.maximaRestante.grados()} (${c.horaMaxima})")
                }

                if (c.proximasHoras.isNotEmpty()) {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        c.proximasHoras.forEach { h ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(h.hora, style = MaterialTheme.typography.bodySmall)
                                Text(h.temperatura.grados(), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(estado.aviso != null) {
                val aviso = estado.aviso
                if (aviso != null) {
                    Card(colors = CardDefaults.cardColors(containerColor = aviso.nivel.color().copy(alpha = 0.15f))) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, null, tint = aviso.nivel.color())
                            Spacer(Modifier.width(8.dp))
                            Text(aviso.mensaje)
                        }
                    }
                }
            }

            // no sacar: lo pide la licencia de open-meteo
            Text("Datos del clima: Open-Meteo.com", style = MaterialTheme.typography.labelSmall)
        }
    }
}
