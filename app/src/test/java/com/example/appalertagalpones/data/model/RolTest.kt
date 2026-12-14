package com.example.appalertagalpones.data.model

import com.example.appalertagalpones.util.Datos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RolTest {

    @Test
    fun hayCuatroRoles() {
        assertEquals(4, Rol.entries.size)
        assertEquals("Administrador", Rol.ADMINISTRADOR.etiqueta)
    }

    @Test
    fun soloOperarioYSupervisorAtiendenGalpones() {
        assertTrue(Rol.OPERARIO.atiendeGalpones)
        assertTrue(Rol.SUPERVISOR.atiendeGalpones)
        assertFalse(Rol.JEFATURA.atiendeGalpones)
        assertFalse(Rol.ADMINISTRADOR.atiendeGalpones)
    }

    @Test
    fun quienVeCadaGalpon() {
        val g = Datos.galpon(1, operarioId = "operario1", supervisorId = "supervisor1")
        assertTrue(Datos.operario.puedeVer(g))
        assertFalse(Datos.operario2.puedeVer(g))
        assertTrue(Datos.supervisor.puedeVer(g))
        assertTrue(Datos.jefatura.puedeVer(g))
        assertTrue(Datos.admin.puedeVer(g))
    }
}
