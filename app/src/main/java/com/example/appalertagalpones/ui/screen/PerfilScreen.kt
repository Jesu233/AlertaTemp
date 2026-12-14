package com.example.appalertagalpones.ui.screen

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.appalertagalpones.data.model.Rol
import com.example.appalertagalpones.ui.components.CampoTexto
import com.example.appalertagalpones.ui.viewmodel.PerfilViewModel

// perfil: ver datos, editarlos (nombre, teléfono, correo) y cambiar la contraseña
@Composable
fun PerfilScreen(viewModel: PerfilViewModel, onCerrarSesion: () -> Unit) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    val usuario = estado.usuario

    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let {
            Toast.makeText(contexto, it, Toast.LENGTH_SHORT).show()
            viewModel.mensajeMostrado()
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Default.Person, null, Modifier.size(96.dp), tint = MaterialTheme.colorScheme.primary)
        Text(usuario?.nombre ?: "", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("${usuario?.rol?.etiqueta ?: ""} · ${usuario?.usuario ?: ""}", style = MaterialTheme.typography.bodyMedium)

        // cambia entre ver y editar con un fundido
        AnimatedContent(targetState = estado.editando, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "perfil") { editando ->
            if (editando) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CampoTexto(estado.nombre, viewModel::onNombre, "Nombre completo", Icons.Default.Person, estado.errores.nombre)
                    CampoTexto(
                        estado.telefono, viewModel::onTelefono, "Teléfono", Icons.Default.Phone,
                        estado.errores.telefono, teclado = KeyboardType.Phone
                    )
                    CampoTexto(
                        estado.correo, viewModel::onCorreo, "Correo", Icons.Default.Email,
                        estado.errores.correo, teclado = KeyboardType.Email
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = viewModel::cancelarEdicion, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                        Button(onClick = viewModel::guardarPerfil, enabled = !estado.guardando, modifier = Modifier.weight(1f)) {
                            if (estado.guardando) {
                                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Text("Guardar")
                            }
                        }
                    }
                }
            } else {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Teléfono: ${usuario?.telefono ?: ""}")
                        Text("Correo: ${usuario?.correo ?: ""}")
                        Spacer(Modifier.height(4.dp))
                        Text(descripcionRol(usuario?.rol), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        if (!estado.editando) {
            OutlinedButton(onClick = viewModel::editar, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Edit, null)
                Spacer(Modifier.width(8.dp))
                Text("Editar perfil")
            }
            OutlinedButton(onClick = viewModel::abrirCambioClave, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Lock, null)
                Spacer(Modifier.width(8.dp))
                Text("Cambiar contraseña")
            }
            OutlinedButton(onClick = onCerrarSesion, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, null)
                Spacer(Modifier.width(8.dp))
                Text("Cerrar sesión")
            }
        }
    }

    if (estado.dialogoClave) {
        AlertDialog(
            onDismissRequest = viewModel::cerrarCambioClave,
            icon = { Icon(Icons.Default.Lock, null) },
            title = { Text("Cambiar contraseña") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CampoTexto(
                        estado.claveActual, viewModel::onClaveActual, "Contraseña actual",
                        Icons.Default.Lock, estado.erroresClave.actual, esClave = true
                    )
                    CampoTexto(
                        estado.claveNueva, viewModel::onClaveNueva, "Nueva contraseña",
                        Icons.Default.Lock, estado.erroresClave.nueva, esClave = true
                    )
                    CampoTexto(
                        estado.confirmacion, viewModel::onConfirmacion, "Repetir nueva contraseña",
                        Icons.Default.Lock, estado.erroresClave.confirmacion, esClave = true
                    )
                    estado.errorClave?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::cambiarClave, enabled = !estado.cambiandoClave) {
                    Text(if (estado.cambiandoClave) "Guardando…" else "Cambiar")
                }
            },
            dismissButton = { TextButton(onClick = viewModel::cerrarCambioClave) { Text("Cancelar") } }
        )
    }
}

private fun descripcionRol(rol: Rol?): String = when (rol) {
    Rol.OPERARIO -> "Ves los galpones asignados a ti y recibes notificaciones críticas."
    Rol.SUPERVISOR -> "Ves los galpones de tu fundo y recibes notificaciones críticas."
    Rol.JEFATURA -> "Consultas todos los galpones, alertas, mediciones y acciones, y administras los galpones (crear, editar y eliminar)."
    Rol.ADMINISTRADOR -> "Registras y administras las cuentas de los trabajadores (crear, editar, cambiar rol y eliminar) y consultas los galpones."
    null -> ""
}
