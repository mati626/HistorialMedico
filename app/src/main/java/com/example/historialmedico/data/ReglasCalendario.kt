package com.example.historialmedico.data

import com.example.historialmedico.util.Fechas
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

//el color del cuadro de un dia segun las tomas marcadas
enum class EstadoTomas { FUTURO, EN_CURSO, SIN_DATOS, NINGUNA, POCAS, MAYORIA, TODAS }

enum class TipoEvento(val nombre: String) {
    CONSULTA("consulta"),
    EXAMEN("examen"),
    VACUNA("vacuna")
}

data class EventoDelDia(val tipo: TipoEvento, val texto: String, val estado: String)

data class ResumenMes(val tomadas: Int, val esperadas: Int, val diasCompletos: Int, val diasConDatos: Int)

object ReglasCalendario {
    private val ZONA_UTC: TimeZone = TimeZone.getTimeZone("UTC")

    //hoy todavia no termina: mientras falten tomas no se pinta como un dia con faltas
    fun estadoTomas(fecha: String, hoy: String, dia: TomasDelDia?): EstadoTomas = when {
        fecha > hoy -> EstadoTomas.FUTURO
        dia == null || dia.esperadas == 0 -> EstadoTomas.SIN_DATOS
        dia.tomadas >= dia.esperadas -> EstadoTomas.TODAS
        fecha == hoy -> EstadoTomas.EN_CURSO
        dia.tomadas == 0 -> EstadoTomas.NINGUNA
        dia.tomadas * 2 >= dia.esperadas -> EstadoTomas.MAYORIA
        else -> EstadoTomas.POCAS
    }

    fun textoTomas(fecha: String, hoy: String, dia: TomasDelDia?): String = when {
        fecha > hoy -> "Este día todavía no llega"
        dia == null || dia.esperadas == 0 -> "Sin datos de tomas"
        fecha == hoy -> "${dia.tomadas} de ${dia.esperadas} tomas marcadas hasta ahora"
        else -> "${dia.tomadas} de ${dia.esperadas} tomas marcadas"
    }

    //"2026-12" con cuantos meses antes o despues
    fun mesMovido(mes: String, cuantos: Int): String {
        val (anio, numero) = mes.split("-").map { it.toInt() }
        val total = anio * 12 + numero - 1 + cuantos
        return String.format(Locale.US, "%04d-%02d", total / 12, total % 12 + 1)
    }

    //semanas de lunes a domingo, null en los cuadros que no son del mes
    fun semanasDelMes(mes: String): List<List<String?>> {
        val (anio, numero) = mes.split("-").map { it.toInt() }
        val calendario = Calendar.getInstance(ZONA_UTC).apply {
            clear()
            set(anio, numero - 1, 1)
        }
        //Calendar cuenta el domingo como 1 y el lunes como 2
        val antes = (calendario.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val dias = calendario.getActualMaximum(Calendar.DAY_OF_MONTH)
        val cuadros = List(antes) { null } + (1..dias).map { String.format(Locale.US, "%s-%02d", mes, it) }
        return cuadros.chunked(7).map { semana -> semana + List(7 - semana.size) { null } }
    }

    //solo dias que ya terminaron, hoy se suma cuando pase
    fun resumenMes(dias: List<TomasDelDia>, hoy: String): ResumenMes {
        val cerrados = dias.filter { it.fecha < hoy && it.esperadas > 0 }
        return ResumenMes(
            tomadas = cerrados.sumOf { minOf(it.tomadas, it.esperadas) },
            esperadas = cerrados.sumOf { it.esperadas },
            diasCompletos = cerrados.count { it.tomadas >= it.esperadas },
            diasConDatos = cerrados.size
        )
    }

    //consultas, examenes con fecha, vacunas puestas y proximas dosis que faltan, por dia
    fun eventosPorDia(
        horas: List<HoraMedica>,
        examenes: List<Examen>,
        vacunas: List<Vacuna>,
        ahora: Long
    ): Map<String, List<EventoDelDia>> {
        val eventos = mutableListOf<Pair<String, EventoDelDia>>()
        horas.sortedBy { it.fechaHora }.forEach { hora ->
            val estado = if (hora.fechaHora > ahora) "Próxima" else ReglasAsistencia.texto(hora.asistio)
            val texto = "${hora.especialidad}, ${Fechas.minutosAHora(Fechas.minutosDelDia(hora.fechaHora))}"
            eventos += Fechas.millisAIso(hora.fechaHora) to EventoDelDia(TipoEvento.CONSULTA, texto, estado)
        }
        examenes.forEach { examen ->
            val fecha = examen.fecha ?: return@forEach
            eventos += fecha to EventoDelDia(TipoEvento.EXAMEN, examen.tipo, examen.estado.etiqueta)
        }
        vacunas.forEach { vacuna ->
            eventos += vacuna.fecha to EventoDelDia(TipoEvento.VACUNA, vacuna.nombre, "Puesta")
        }
        ReglasVacuna.pendientes(vacunas, Fechas.millisAIso(ahora)).forEach { vacuna ->
            val proxima = vacuna.proximaDosis ?: return@forEach
            eventos += proxima to EventoDelDia(TipoEvento.VACUNA, vacuna.nombre, "Próxima dosis")
        }
        return eventos.groupBy({ it.first }, { it.second })
    }
}
