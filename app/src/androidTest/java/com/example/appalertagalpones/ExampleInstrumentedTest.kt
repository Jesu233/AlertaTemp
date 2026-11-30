package com.example.appalertagalpones

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4

import org.junit.Test
import org.junit.runner.RunWith

import org.junit.Assert.*

// test de ejemplo que corre en el emulador o celular (no es parte de la entrega)
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @Test
    fun useAppContext() {
        // contexto de la app que se prueba
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.example.appalertagalpones", appContext.packageName)
    }
}