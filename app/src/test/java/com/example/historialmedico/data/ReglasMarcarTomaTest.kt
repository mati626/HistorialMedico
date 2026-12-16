package com.example.historialmedico.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val OCHO = 8 * 60

class ReglasMarcarTomaTest {

    private val medicamento = Medicamento(id = 1, pacienteId = 1, nombre = "Losartán", dosis = "50 mg")
    private val alarma = Alarma(id = 10, medicamentoId = 1, hora = OCHO)

    @Test
    fun sePuedeMarcar_recordatorioSinCambios_marca() {
        assertTrue(ReglasMarcarToma.sePuedeMarcar(alarma, medicamento, OCHO))
    }

    //le quitaron esa hora al medicamento despues de llegar la notificacion
    @Test
    fun sePuedeMarcar_alarmaBorrada_noMarca() {
        assertFalse(ReglasMarcarToma.sePuedeMarcar(null, medicamento, OCHO))
    }

    @Test
    fun sePuedeMarcar_otraHora_noMarca() {
        assertFalse(ReglasMarcarToma.sePuedeMarcar(alarma, medicamento, OCHO + 60))
    }

    //suspendido no aparece en Hoy, marcarlo descontaria pastillas sin que se vea
    @Test
    fun sePuedeMarcar_medicamentoSuspendido_noMarca() {
        val suspendido = medicamento.copy(suspendidoDesde = "2026-12-16")
        assertFalse(ReglasMarcarToma.sePuedeMarcar(alarma.copy(activo = false), suspendido, OCHO))
        assertFalse(ReglasMarcarToma.sePuedeMarcar(alarma, suspendido, OCHO))
    }
}
