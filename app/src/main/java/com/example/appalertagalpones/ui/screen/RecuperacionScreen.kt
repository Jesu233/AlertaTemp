package com.example.appalertagalpones.ui.screen

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.appalertagalpones.ui.components.CampoTexto
import com.example.appalertagalpones.ui.viewmodel.PasoRecuperacion
import com.example.appalertagalpones.ui.viewmodel.RecuperacionViewModel

// recuperar contraseña desde el login: pedir código -> código + clave nueva -> listo
@Composable
fun RecuperacionScreen(viewModel: RecuperacionViewModel, onVolver: () -> Unit) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val contexto = LocalContext.current

    // el código llega como notificación, así que se pide el permiso al entrar (android 13+)
    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) permiso.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 480.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver al inicio de sesión") }
                Text("Recuperar contraseña", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Icon(Icons.Default.LockOpen, null, Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)

            // cada paso entra deslizándose desde la derecha
            AnimatedContent(
                targetState = estado.paso,
                transitionSpec = { (slideInHorizontally { it } + fadeIn()) togetherWith (slideOutHorizontally { -it } + fadeOut()) },
                label = "pasos"
            ) { paso ->
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (paso) {
                        PasoRecuperacion.SOLICITAR -> {
                            Text(
                                "Ingresa tu usuario y el correo registrado en tu cuenta. Te enviaremos un código de verificación de 6 dígitos.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            CampoTexto(estado.usuario, viewModel::onUsuario, "Usuario", Icons.Default.AccountCircle, estado.errores.usuario)
                            CampoTexto(
                                estado.correo, viewModel::onCorreo, "Correo registrado", Icons.Default.Email,
                                estado.errores.correo, teclado = KeyboardType.Email
                            )
                            BotonCargando("Enviar código", estado.enviando, viewModel::solicitarCodigo)
                        }

                        PasoRecuperacion.RESTABLECER -> {
                            estado.aviso?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                            estado.codigoEnPantalla?.let { codigo ->
                                Card(
                                    Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                                ) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text("Modo demostración (sin permiso de notificaciones)", style = MaterialTheme.typography.labelMedium)
                                        Text("Tu código es $codigo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            CampoTexto(
                                estado.codigo, viewModel::onCodigo, "Código de 6 dígitos", Icons.Default.Sms,
                                estado.errores.codigo, teclado = KeyboardType.NumberPassword
                            )
                            CampoTexto(estado.clave, viewModel::onClave, "Nueva contraseña", Icons.Default.Lock, estado.errores.clave, esClave = true)
                            CampoTexto(
                                estado.confirmacion, viewModel::onConfirmacion, "Repetir nueva contraseña",
                                Icons.Default.Lock, estado.errores.confirmacion, esClave = true
                            )
                            BotonCargando("Cambiar contraseña", estado.enviando, viewModel::restablecer)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                TextButton(onClick = viewModel::volverAlInicio) { Text("Cambiar datos") }
                                TextButton(onClick = viewModel::solicitarCodigo, enabled = !estado.enviando) { Text("Reenviar código") }
                            }
                        }

                        PasoRecuperacion.LISTO -> {
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.CheckCircle, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Tu contraseña se cambió. Ya puedes iniciar sesión con la nueva.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(16.dp))
                                Button(onClick = onVolver, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Ir a iniciar sesión") }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = estado.errorGeneral != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(8.dp))
                    Text(estado.errorGeneral ?: "", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun BotonCargando(texto: String, cargando: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = !cargando, modifier = Modifier.fillMaxWidth().height(52.dp)) {
        if (cargando) {
            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
        } else {
            Text(texto)
        }
    }
}
