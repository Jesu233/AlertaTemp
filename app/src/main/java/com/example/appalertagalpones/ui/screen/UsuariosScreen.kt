package com.example.appalertagalpones.ui.screen

import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.appalertagalpones.data.model.Rol
import com.example.appalertagalpones.data.model.Usuario
import com.example.appalertagalpones.ui.viewmodel.UsuariosViewModel

// solo administrador: cuentas de los trabajadores (registrar, editar, eliminar)
@Composable
fun UsuariosScreen(
    viewModel: UsuariosViewModel,
    onRegistrar: () -> Unit,
    onEditar: (Usuario) -> Unit
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    var porEliminar by remember { mutableStateOf<Usuario?>(null) }

    // se recarga cada vez que se vuelve del formulario
    LaunchedEffect(Unit) { viewModel.cargar() }
    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let {
            Toast.makeText(contexto, it, Toast.LENGTH_SHORT).show()
            viewModel.mensajeMostrado()
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Cuentas de la empresa", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Las cuentas las registra el administrador; cada trabajador puede editar su perfil y contraseña.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = estado.filtro == null, onClick = { viewModel.filtrar(null) }, label = { Text("Todos") })
                    Rol.entries.forEach { rol ->
                        FilterChip(selected = estado.filtro == rol, onClick = { viewModel.filtrar(rol) }, label = { Text(rol.etiqueta) })
                    }
                }
            }
            if (estado.cargando) item { CircularProgressIndicator() }
            estado.error?.let { error ->
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(error, color = MaterialTheme.colorScheme.error)
                        OutlinedButton(onClick = viewModel::cargar) { Text("Reintentar") }
                    }
                }
            }
            if (!estado.cargando && estado.error == null && estado.visibles.isEmpty()) {
                item { Text("No hay cuentas con este rol.", style = MaterialTheme.typography.bodyMedium) }
            }
            items(estado.visibles, key = { it.usuario }) { u ->
                TarjetaUsuario(
                    usuario = u,
                    esPropio = u.usuario == estado.actual,
                    onEditar = { onEditar(u) },
                    onEliminar = { porEliminar = u },
                    modifier = Modifier.animateItem()
                )
            }
        }

        ExtendedFloatingActionButton(
            onClick = onRegistrar,
            icon = { Icon(Icons.Default.PersonAdd, null) },
            text = { Text("Registrar trabajador") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        )
    }

    porEliminar?.let { u ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            icon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Eliminar cuenta") },
            text = { Text("¿Eliminar la cuenta de ${u.nombre} (${u.usuario})? Ya no podrá iniciar sesión.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.eliminar(u)
                    porEliminar = null
                }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun TarjetaUsuario(
    usuario: Usuario,
    esPropio: Boolean,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier.fillMaxWidth().animateContentSize()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.AccountCircle, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    if (esPropio) "${usuario.nombre} (tú)" else usuario.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text("Usuario: ${usuario.usuario}", style = MaterialTheme.typography.bodySmall)
                Text(usuario.correo, style = MaterialTheme.typography.bodySmall)
                AssistChip(onClick = {}, label = { Text(usuario.rol.etiqueta) })
            }
            IconButton(onClick = onEditar) { Icon(Icons.Default.Edit, "Editar cuenta") }
            if (!esPropio) {
                IconButton(onClick = onEliminar) {
                    Icon(Icons.Default.Delete, "Eliminar cuenta", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
