package com.example.appalertagalpones.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.appalertagalpones.data.model.Rol
import com.example.appalertagalpones.data.model.Umbrales
import com.example.appalertagalpones.data.model.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "preferencias_usuario")

class PreferenciasRepository(private val context: Context) {

    companion object {
        private val USUARIO = stringPreferencesKey("usuario_id")
        private val NOMBRE = stringPreferencesKey("usuario_nombre")
        private val ROL = stringPreferencesKey("usuario_rol")
        private val TELEFONO = stringPreferencesKey("usuario_telefono")
        private val CORREO = stringPreferencesKey("usuario_correo")
        private val RECORDAR = booleanPreferencesKey("recordar_sesion")
        private val T_ADV = doublePreferencesKey("temp_advertencia")
        private val T_CRIT = doublePreferencesKey("temp_critico")
        private val H_ADV = doublePreferencesKey("hum_advertencia")
        private val H_CRIT = doublePreferencesKey("hum_critico")
    }

    // usuario de la sesión tal como viene de ms-usuarios, la clave nunca se guarda
    val usuario: Flow<Usuario?> = context.dataStore.data.map { it.leerUsuario() }

    val recordarSesion: Flow<Boolean> = context.dataStore.data.map { it[RECORDAR] ?: false }

    val umbrales: Flow<Umbrales> = context.dataStore.data.map { p ->
        val d = Umbrales()
        Umbrales(
            tempAdvertencia = p[T_ADV] ?: d.tempAdvertencia,
            tempCritico = p[T_CRIT] ?: d.tempCritico,
            humAdvertencia = p[H_ADV] ?: d.humAdvertencia,
            humCritico = p[H_CRIT] ?: d.humCritico
        )
    }

    private fun Preferences.leerUsuario(): Usuario? {
        val id = this[USUARIO] ?: return null
        val rol = this[ROL]?.let { runCatching { Rol.valueOf(it) }.getOrNull() } ?: return null
        return Usuario(
            usuario = id,
            clave = "",
            nombre = this[NOMBRE] ?: id,
            rol = rol,
            telefono = this[TELEFONO] ?: "",
            correo = this[CORREO] ?: ""
        )
    }

    suspend fun iniciarSesion(usuario: Usuario, recordar: Boolean) {
        context.dataStore.edit {
            it[USUARIO] = usuario.usuario
            it[NOMBRE] = usuario.nombre
            it[ROL] = usuario.rol.name
            it[TELEFONO] = usuario.telefono
            it[CORREO] = usuario.correo
            it[RECORDAR] = recordar
        }
    }

    // después de editar el perfil: refresca los datos guardados sin tocar "mantener sesión"
    suspend fun actualizarUsuario(usuario: Usuario) {
        context.dataStore.edit {
            if (it[USUARIO] != usuario.usuario) return@edit
            it[NOMBRE] = usuario.nombre
            it[ROL] = usuario.rol.name
            it[TELEFONO] = usuario.telefono
            it[CORREO] = usuario.correo
        }
    }

    suspend fun cerrarSesion() {
        context.dataStore.edit {
            it.remove(USUARIO)
            it.remove(NOMBRE)
            it.remove(ROL)
            it.remove(TELEFONO)
            it.remove(CORREO)
            it.remove(RECORDAR)
        }
    }

    suspend fun guardarUmbrales(u: Umbrales) {
        context.dataStore.edit {
            it[T_ADV] = u.tempAdvertencia
            it[T_CRIT] = u.tempCritico
            it[H_ADV] = u.humAdvertencia
            it[H_CRIT] = u.humCritico
        }
    }
}
