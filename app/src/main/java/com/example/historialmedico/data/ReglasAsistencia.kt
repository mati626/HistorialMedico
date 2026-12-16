package com.example.historialmedico.data

//si fue a cada hora medica, lo usa el calendario
object ReglasAsistencia {
    private const val UNA_HORA = 3_600_000L
    private const val SIETE_DIAS = 7 * 24 * UNA_HORA

    //se responde desde la hora de la consulta, antes todavia no se sabe
    fun sePuedeResponder(horaMedica: HoraMedica, ahora: Long): Boolean = horaMedica.fechaHora <= ahora

    //Hoy pregunta por la ultima de la semana sin respuesta, desde una hora despues para no preguntar en la sala de espera
    fun porResponder(horas: List<HoraMedica>, ahora: Long): HoraMedica? =
        horas.filter { it.asistio == null && ahora - it.fechaHora in UNA_HORA..SIETE_DIAS }
            .maxByOrNull { it.fechaHora }

    //si al editarla queda en el futuro, la respuesta anterior ya no vale
    fun alGuardar(fechaHora: Long, anterior: Boolean?, ahora: Long): Boolean? =
        if (fechaHora > ahora) null else anterior

    fun texto(asistio: Boolean?): String = when (asistio) {
        true -> "Asistió"
        false -> "No asistió"
        null -> "Sin responder"
    }
}
