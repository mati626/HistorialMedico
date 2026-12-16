package com.example.historialmedico.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val UNA_HORA = 3_600_000L
private const val AHORA = 1_000L * UNA_HORA

class ReglasAsistenciaTest {

    private fun consulta(id: Long, haceHoras: Long, asistio: Boolean? = null) = HoraMedica(
        id = id,
        pacienteId = 1,
        especialidad = "Cardiología",
        fechaHora = AHORA - haceHoras * UNA_HORA,
        lugar = "CESFAM",
        asistio = asistio
    )

    //recien empezada todavia puede estar en la sala de espera
    @Test
    fun porResponder_haceMenosDeUnaHora_noPregunta() {
        assertNull(ReglasAsistencia.porResponder(listOf(consulta(1, haceHoras = 0)), AHORA))
    }

    @Test
    fun porResponder_haceMasDeUnaSemana_noPregunta() {
        assertNull(ReglasAsistencia.porResponder(listOf(consulta(1, haceHoras = 7 * 24 + 1)), AHORA))
    }

    //pregunta por la mas reciente sin respuesta, la ya respondida no cuenta
    @Test
    fun porResponder_variasPasadas_laMasRecienteSinResponder() {
        val horas = listOf(
            consulta(1, haceHoras = 48),
            consulta(2, haceHoras = 24),
            consulta(3, haceHoras = 2, asistio = true)
        )
        assertEquals(2L, ReglasAsistencia.porResponder(horas, AHORA)?.id)
    }

    //una consulta movida al futuro todavia no ocurre
    @Test
    fun alGuardar_movidaAlFuturo_quitaLaRespuesta() {
        assertNull(ReglasAsistencia.alGuardar(AHORA + UNA_HORA, anterior = true, ahora = AHORA))
    }

    @Test
    fun alGuardar_sigueEnElPasado_conservaLaRespuesta() {
        assertEquals(false, ReglasAsistencia.alGuardar(AHORA - UNA_HORA, anterior = false, ahora = AHORA))
    }
}
