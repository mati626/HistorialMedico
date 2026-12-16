package com.example.historialmedico.data

//el boton de la notificacion marca la toma sin abrir la app
object ReglasMarcarToma {

    //solo si el recordatorio sigue igual que cuando llego la notificacion
    //alarma borrada, apagada o con otra hora, o medicamento suspendido: no se marca nada,
    //asi no se descuentan pastillas de una toma que ya no aparece en Hoy
    fun sePuedeMarcar(alarma: Alarma?, medicamento: Medicamento, hora: Int): Boolean =
        alarma != null &&
            alarma.activo &&
            alarma.hora == hora &&
            alarma.medicamentoId == medicamento.id &&
            medicamento.suspendidoDesde == null
}
