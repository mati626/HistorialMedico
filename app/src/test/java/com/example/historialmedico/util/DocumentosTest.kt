package com.example.historialmedico.util

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DocumentosTest {

    @get:Rule
    val carpeta = TemporaryFolder()

    private val ahora = 1_800_000_000_000L
    private val unaHora = 60 * 60 * 1000L

    //un archivo de la carpeta documentos con la fecha de modificacion que se le pida
    private fun archivo(nombre: String, modificado: Long) =
        carpeta.newFile(nombre).apply { setLastModified(modificado) }

    //borrar uno que si es de un registro seria perder el documento del paciente
    @Test
    fun huerfanos_soloLosQueNingunRegistroUsa() {
        val usado = archivo("usado.jpg", ahora - 2 * unaHora)
        val suelto = archivo("suelto.jpg", ahora - 2 * unaHora)
        //la ruta guardada empieza distinto que la del archivo, igual se reconoce por el nombre
        val enUso = listOf("file:///data/user/0/com.example.historialmedico/files/documentos/usado.jpg")

        val huerfanos = Documentos.huerfanos(listOf(usado, suelto), enUso, ahora)

        assertEquals(listOf(suelto), huerfanos)
    }

    //uno recien escaneado puede estar en un formulario que todavia no se guarda
    @Test
    fun huerfanos_noBorraLosDeLaUltimaHora() {
        val reciente = archivo("reciente.jpg", ahora - unaHora / 2)
        val antiguo = archivo("antiguo.jpg", ahora - 2 * unaHora)

        val huerfanos = Documentos.huerfanos(listOf(reciente, antiguo), emptyList(), ahora)

        assertEquals(listOf(antiguo), huerfanos)
    }
}
