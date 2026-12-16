package com.example.historialmedico.data

import com.example.historialmedico.util.Fechas
import com.example.historialmedico.util.ReglasTexto

object ReglasVacuna {
    //el aviso de la proxima dosis llega a las 9:00, una hora en que el vacunatorio esta abierto
    const val HORA_AVISO = 9 * 60
    private const val UN_DIA = 86_400_000L

    //solo se registran vacunas ya puestas, la que falta va en proxima dosis
    fun validarFecha(fecha: String?, hoy: String): String? = when {
        fecha == null -> "Indique la fecha en que se vacunó"
        fecha > hoy -> "La fecha de vacunación no puede ser futura"
        else -> null
    }

    fun validarProxima(fecha: String?, proxima: String?): String? =
        if (fecha != null && proxima != null && proxima <= fecha)
            "La próxima dosis debe ser después de la fecha de vacunación"
        else null

    //la misma vacuna el mismo dia es un registro repetido, idPropio excluye la que se esta editando
    fun validarRepetida(nombre: String, fecha: String, vacunas: List<Vacuna>, idPropio: Long): String? =
        if (vacunas.any { it.id != idPropio && it.fecha == fecha && mismoNombre(it.nombre, nombre) })
            "Ya registró esta vacuna en esa fecha"
        else null

    //las proximas dosis que faltan: no pasadas y sin otra del mismo nombre puesta despues
    fun pendientes(vacunas: List<Vacuna>, hoy: String): List<Vacuna> =
        vacunas.filter { vacuna ->
            val proxima = vacuna.proximaDosis
            proxima != null && proxima >= hoy && vacunas.none { otra ->
                otra.id != vacuna.id && mismoNombre(otra.nombre, vacuna.nombre) && otra.fecha > vacuna.fecha
            }
        }

    //la mas cercana de las pendientes, la que muestra Hoy
    fun proxima(vacunas: List<Vacuna>, hoy: String): Vacuna? =
        pendientes(vacunas, hoy).minByOrNull { it.proximaDosis.orEmpty() }

    //momento del aviso: a las 9:00, diasAntes dias antes de la proxima dosis
    fun recordatorio(proximaDosis: String, diasAntes: Int): Long? {
        val dia = Fechas.isoAUtcMillis(proximaDosis) ?: return null
        return Fechas.combinar(dia - diasAntes * UN_DIA, HORA_AVISO / 60, HORA_AVISO % 60)
    }

    private fun mismoNombre(a: String, b: String): Boolean =
        ReglasTexto.normalizar(a).equals(ReglasTexto.normalizar(b), ignoreCase = true)
}
