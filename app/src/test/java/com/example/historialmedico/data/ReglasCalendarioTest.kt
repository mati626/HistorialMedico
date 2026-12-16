package com.example.historialmedico.data

import org.junit.Assert.assertEquals
import org.junit.Test

private const val HOY = "2026-12-16"

class ReglasCalendarioTest {

    private fun dia(fecha: String, esperadas: Int, tomadas: Int) = TomasDelDia(1, fecha, esperadas, tomadas)

    //el dia todavia no termina, no se pinta como un dia con faltas
    @Test
    fun estadoTomas_hoyConFaltantes_quedaEnCurso() {
        assertEquals(EstadoTomas.EN_CURSO, ReglasCalendario.estadoTomas(HOY, HOY, dia(HOY, 3, 0)))
    }

    @Test
    fun estadoTomas_diaPasado_segunLasMarcadas() {
        val ayer = "2026-12-15"
        assertEquals(EstadoTomas.NINGUNA, ReglasCalendario.estadoTomas(ayer, HOY, dia(ayer, 4, 0)))
        assertEquals(EstadoTomas.POCAS, ReglasCalendario.estadoTomas(ayer, HOY, dia(ayer, 4, 1)))
        assertEquals(EstadoTomas.MAYORIA, ReglasCalendario.estadoTomas(ayer, HOY, dia(ayer, 4, 2)))
        assertEquals(EstadoTomas.TODAS, ReglasCalendario.estadoTomas(ayer, HOY, dia(ayer, 4, 4)))
    }

    //sin fila no se sabe si falto, por ejemplo antes de esta version
    @Test
    fun estadoTomas_sinFila_sinDatos() {
        assertEquals(EstadoTomas.SIN_DATOS, ReglasCalendario.estadoTomas("2026-12-01", HOY, null))
    }

    //el 1 de diciembre de 2026 es martes, el lunes queda vacio
    @Test
    fun semanasDelMes_empiezaEnLunes() {
        val semanas = ReglasCalendario.semanasDelMes("2026-12")
        assertEquals(listOf(null, "2026-12-01", "2026-12-02", "2026-12-03", "2026-12-04", "2026-12-05", "2026-12-06"), semanas.first())
        assertEquals("2026-12-31", semanas.last()[3])
    }

    @Test
    fun semanasDelMes_febreroBisiesto_tiene29() {
        val semanas = ReglasCalendario.semanasDelMes("2028-02")
        assertEquals(listOf("2028-02-28", "2028-02-29", null, null, null, null, null), semanas.last())
    }

    @Test
    fun mesMovido_cruzaElAnio() {
        assertEquals("2027-01", ReglasCalendario.mesMovido("2026-12", 1))
        assertEquals("2026-12", ReglasCalendario.mesMovido("2027-01", -1))
    }

    //hoy no cuenta hasta que termine, ni un dia sin recordatorios
    @Test
    fun resumenMes_soloDiasTerminados() {
        val dias = listOf(dia("2026-12-14", 3, 3), dia("2026-12-15", 3, 1), dia(HOY, 3, 0))
        assertEquals(ResumenMes(tomadas = 4, esperadas = 6, diasCompletos = 1, diasConDatos = 2), ReglasCalendario.resumenMes(dias, HOY))
    }
}
