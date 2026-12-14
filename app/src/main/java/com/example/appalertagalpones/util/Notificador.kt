package com.example.appalertagalpones.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.appalertagalpones.MainActivity

// recurso nativo: notificaciones de alerta crítica (preguntas 2 y 4)
class Notificador(private val context: Context) {
    private val canalId = "alertas_criticas"
    private val canalCuenta = "seguridad_cuenta"

    init {
        val canal = NotificationChannel(canalId, "Alertas críticas", NotificationManager.IMPORTANCE_HIGH)
            .apply { description = "Eventos críticos de temperatura y humedad en galpones" }
        val cuenta = NotificationChannel(canalCuenta, "Seguridad de la cuenta", NotificationManager.IMPORTANCE_HIGH)
            .apply { description = "Códigos para recuperar la contraseña" }
        context.getSystemService(NotificationManager::class.java).createNotificationChannels(listOf(canal, cuenta))
    }

    private fun permitido(): Boolean = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    // simula el sms con el código de recuperación, devuelve false si no hay permiso para notificar
    @SuppressLint("MissingPermission")
    fun codigoRecuperacion(codigo: String, minutos: Int): Boolean {
        if (!permitido()) return false
        val notificacion = NotificationCompat.Builder(context, canalCuenta)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle("Código de verificación: $codigo")
            .setContentText("Úsalo para recuperar tu contraseña. Vence en $minutos minutos.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(ID_CODIGO, notificacion)
        return true
    }

    @SuppressLint("MissingPermission")
    fun alertaCritica(id: Int, titulo: String, texto: String) {
        if (!permitido()) return

        val abrir = PendingIntent.getActivity(
            context, id, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notificacion = NotificationCompat.Builder(context, canalId)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Alerta crítica: $titulo")
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, notificacion)
    }

    companion object {
        private const val ID_CODIGO = 9_000
    }
}
