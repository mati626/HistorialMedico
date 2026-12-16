package com.example.historialmedico.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

private const val HOY = "2026-12-16"

class ReglasVacunaTest {

    private fun vacuna(id: Long, nombre: String, fecha: String, proxima: String? = null) =
        Vacuna(id = id, pacienteId = 1, nombre = nombre, dosis = DosisVacuna.PRIMERA, fecha = fecha, proximaDosis = proxima)

    @Test
    fun validarFecha_futura_error() {
        assertEquals(
            "La fecha de vacunación no puede ser futura",
            ReglasVacuna.validarFecha("2026-12-17", HOY)
        )
    }

    @Test
    fun validarFecha_hoy_valida() {
        assertNull(ReglasVacuna.validarFecha(HOY, HOY))
    }

    //la proxima dosis el mismo dia que la vacuna no tiene sentido
    @Test
    fun validarProxima_mismoDia_error() {
        assertEquals(
            "La próxima dosis debe ser después de la fecha de vacunación",
            ReglasVacuna.validarProxima("2026-12-01", "2026-12-01")
        )
    }

    //con distinto espacio o mayusculas sigue siendo la misma vacuna
    @Test
    fun validarRepetida_mismoNombreYFecha_error() {
        val vacunas = listOf(vacuna(1, "Influenza", "2026-04-10"))
        assertEquals(
            "Ya registró esta vacuna en esa fecha",
            ReglasVacuna.validarRepetida(" influenza ", "2026-04-10", vacunas, idPropio = 0)
        )
    }

    //al editar no choca consigo misma
    @Test
    fun validarRepetida_laMismaQueSeEdita_valida() {
        val vacunas = listOf(vacuna(1, "Influenza", "2026-04-10"))
        assertNull(ReglasVacuna.validarRepetida("Influenza", "2026-04-10", vacunas, idPropio = 1))
    }

    //si la segunda dosis ya se registro, la proxima de la primera ya no falta
    @Test
    fun proxima_dosisYaPuesta_noSeMuestra() {
        val vacunas = listOf(
            vacuna(1, "Hepatitis B", "2026-10-01", proxima = "2026-11-01"),
            vacuna(2, "Hepatitis B", "2026-11-02", proxima = "2027-04-01"),
            vacuna(3, "Influenza", "2026-04-10", proxima = "2027-04-10")
        )
        assertEquals(2L, ReglasVacuna.proxima(vacunas, HOY)?.id)
    }

    @Test
    fun proxima_soloPasadas_null() {
        val vacunas = listOf(vacuna(1, "Hepatitis B", "2026-10-01", proxima = "2026-11-01"))
        assertNull(ReglasVacuna.proxima(vacunas, HOY))
    }

    //un dia antes a las 9:00 de la hora del telefono
    @Test
    fun recordatorio_unDiaAntes_nueveDeLaMananaDelDiaAnterior() {
        val esperado = Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.DECEMBER, 19, 9, 0)
        }.timeInMillis
        assertEquals(esperado, ReglasVacuna.recordatorio("2026-12-20", 1))
    }
}
