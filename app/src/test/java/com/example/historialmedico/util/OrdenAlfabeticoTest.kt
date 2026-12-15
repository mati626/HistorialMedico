package com.example.historialmedico.util

import org.junit.Assert.assertEquals
import org.junit.Test

class OrdenAlfabeticoTest {

    //antes "ana" y "Ángela" quedaban al final, despues de "Zoe"
    @Test
    fun ordenar_minusculasYTildesVanConSuLetra() {
        val ordenados = OrdenAlfabetico.ordenar(listOf("Zoe", "ana", "Ángela", "Bruno")) { it }
        assertEquals(listOf("ana", "Ángela", "Bruno", "Zoe"), ordenados)
    }

    //en español la ñ es una letra aparte, despues de la n
    @Test
    fun ordenar_eneDespuesDeLaN() {
        val ordenados = OrdenAlfabetico.ordenar(listOf("Ñandú", "Olga", "Nora")) { it }
        assertEquals(listOf("Nora", "Ñandú", "Olga"), ordenados)
    }
}
