package com.example.historialmedico.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReglasRespaldoTest {

    @Test
    fun validarNueva_sieteCaracteres_esCorta() {
        assertEquals(
            "La contraseña debe tener al menos 8 caracteres",
            ReglasRespaldo.validarNueva("1234567", "1234567")
        )
    }

    //justo el minimo ya sirve
    @Test
    fun validarNueva_ochoCaracteres_esValida() {
        assertNull(ReglasRespaldo.validarNueva("abcd1234", "abcd1234"))
    }

    //ocho espacios tienen el largo pero no protegen nada
    @Test
    fun validarNueva_soloEspacios_noSirve() {
        assertEquals(
            "La contraseña no puede ser solo espacios",
            ReglasRespaldo.validarNueva("        ", "        ")
        )
    }

    //una letra distinta al repetirla dejaria un respaldo que nadie puede abrir
    @Test
    fun validarNueva_distintas_noCoinciden() {
        assertEquals(
            "Las contraseñas no coinciden",
            ReglasRespaldo.validarNueva("abcd1234", "abcd1235")
        )
    }

    //el nombre del archivo no lleva datos del paciente
    @Test
    fun nombreArchivo_soloLaFecha() {
        assertEquals("historial-medico-2026-12-16.respaldo", ReglasRespaldo.nombreArchivo("2026-12-16"))
    }
}
