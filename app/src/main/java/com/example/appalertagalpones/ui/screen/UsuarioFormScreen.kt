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
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import com.example.appalertagalpones.data.model.Rol
import com.example.appalertagalpones.ui.components.CampoTexto
import com.example.appalertagalpones.ui.components.SelectorDesplegable
import com.example.appalertagalpones.ui.viewmodel.UsuarioFormViewModel

// registrar trabajador o editar su cuenta (solo administrador), se guarda en ms-usuarios
@Composable
fun UsuarioFormScreen(viewModel: UsuarioFormViewModel, onGuardado: () -> Unit) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val contexto = LocalContext.current

    LaunchedEffect(estado.guardado) {
        if (estado.guardado) {
            Toast.makeText(contexto, if (estado.esNuevo) "Trabajador registrado" else "Cuenta actualizada", Toast.LENGTH_SHORT).show()
            onGuardado()
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            if (estado.esNuevo) "Registrar trabajador" else "Editar cuenta de ${estado.usuario}",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        if (estado.esNuevo) {
            CampoTexto(estado.usuario, viewModel::onUsuario, "Usuario (para iniciar sesión)", Icons.Default.AccountCircle, estado.errores.usuario)
        }
        CampoTexto(estado.nombre, viewModel::onNombre, "Nombre completo", Icons.Default.Person, estado.errores.nombre)

        if (estado.esPropio) {
            Card(Modifier.fillMaxWidth()) {
                Text(
                    "Rol: ${estado.rol?.etiqueta ?: ""} (no puedes cambiar tu propio rol)",
                    Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            SelectorDesplegable(
                etiqueta = "Rol",
                seleccion = estado.rol?.etiqueta ?: "Selecciona",
                opciones = Rol.entries.map { it.etiqueta to it },
                onSeleccion = viewModel::onRol,
                error = estado.errores.rol
            )
        }

        CampoTexto(
            estado.telefono, viewModel::onTelefono, "Teléfono", Icons.Default.Phone,
            estado.errores.telefono, teclado = KeyboardType.Phone
        )
        CampoTexto(
            estado.correo, viewModel::onCorreo, "Correo", Icons.Default.Email,
            estado.errores.correo, teclado = KeyboardType.Email
        )

        Text(
            if (estado.esNuevo) "Contraseña inicial: el trabajador la puede cambiar después en su perfil."
            else "Nueva contraseña: déjala vacía para mantener la actual.",
            style = MaterialTheme.typography.bodySmall
        )
        CampoTexto(
            estado.clave, viewModel::onClave, if (estado.esNuevo) "Contraseña inicial" else "Nueva contraseña (opcional)",
            Icons.Default.Lock, estado.errores.clave, esClave = true
        )
        if (estado.esNuevo || estado.clave.isNotEmpty()) {
            CampoTexto(
                estado.confirmacion, viewModel::onConfirmacion, "Repetir contraseña",
                Icons.Default.Lock, estado.errores.confirmacion, esClave = true
            )
        }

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
                Text(if (estado.esNuevo) "Registrar" else "Guardar cambios")
            }
        }
    }
}
