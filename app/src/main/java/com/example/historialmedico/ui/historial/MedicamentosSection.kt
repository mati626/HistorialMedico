package com.example.historialmedico.ui.historial

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.example.historialmedico.ui.components.AvisoRecordatorios
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.historialmedico.alarms.AlarmScheduler
import com.example.historialmedico.alarms.RecordatorioReceiver
import com.example.historialmedico.data.Alarma
import com.example.historialmedico.data.AlarmaDao
import com.example.historialmedico.data.Medicamento
import com.example.historialmedico.data.MedicamentoDao
import com.example.historialmedico.data.Paciente
import com.example.historialmedico.data.ReglasPastillas
import com.example.historialmedico.util.Documentos
import com.example.historialmedico.util.Fechas
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal const val MAX_MEDICAMENTOS_POR_PACIENTE = 10

//lista de medicamentos, el detalle y el formulario se abren en su propia pantalla
@Composable
fun MedicamentosSection(
    dao: MedicamentoDao,
    alarmaDao: AlarmaDao,
    paciente: Paciente,
    detalleId: Long?,
    agregando: Boolean,
    editando: Boolean,
    onVerDetalle: (Long) -> Unit,
    onAgregar: () -> Unit,
    onEditar: () -> Unit,
    onVolver: () -> Unit
) {
    //null hasta que Room responde, asi no aparece "no hay medicamentos" por un instante
    val medicamentos = remember(paciente.id) { dao.getByPaciente(paciente.id) }
        .collectAsState(initial = null).value
    val alarmas = remember(paciente.id) { alarmaDao.getDeMedicamentos(paciente.id) }
        .collectAsState(initial = null).value
    //este scope sigue vivo al cerrar el detalle o el formulario, asi guardar o borrar no se corta
    val scope = rememberCoroutineScope()
    val appContext = LocalContext.current.applicationContext

    when {
        agregando -> MedicamentoFormulario(
            paciente = paciente,
            existentes = medicamentos.orEmpty(),
            inicial = null,
            onGuardar = { medicamento, horas ->
                scope.launch {
                    withContext(NonCancellable) {
                        dao.insertConAlarmas(medicamento, horas).forEach {
                            AlarmScheduler.programar(appContext, it)
                        }
                    }
                }
                onVolver()
            }
        )

        detalleId != null -> {
            val medicamento = medicamentos?.firstOrNull { it.id == detalleId }
            val alarmasDelMedicamento = alarmas.orEmpty().filter { it.medicamentoId == detalleId }
            when {
                medicamentos == null || alarmas == null -> Unit //todavia cargando
                //ya no existe, por ejemplo si se borro y la app se reabrio en el detalle
                //editando en la clave: si estaba editando vuelve dos veces, hasta la lista
                medicamento == null -> LaunchedEffect(detalleId, editando) { onVolver() }
                editando -> MedicamentoFormulario(
                    paciente = paciente,
                    existentes = medicamentos,
                    inicial = medicamento,
                    horasIniciales = horasDe(alarmasDelMedicamento),
                    onGuardar = { cambiado, horas ->
                        //horas por diferencia: las que siguen no se tocan, asi la de hoy no se pierde
                        val anteriores = horasDe(alarmasDelMedicamento)
                        val quitadas = alarmasDelMedicamento.filter { it.hora !in horas }
                        val nuevas = horas.filter { it !in anteriores }
                        quitadas.forEach { AlarmScheduler.cancelar(appContext, it.id) }
                        scope.launch {
                            withContext(NonCancellable) {
                                dao.updateConAlarmas(cambiado, quitadas, nuevas).forEach {
                                    AlarmScheduler.programar(appContext, it)
                                }
                                //si se escaneo otra receta, la anterior se borra recien ahora que ya se guardo
                                val anterior = medicamento.documentoUri
                                if (anterior != null && anterior != cambiado.documentoUri) {
                                    Documentos.borrar(anterior)
                                }
                            }
                        }
                        onVolver()
                    }
                )

                else -> MedicamentoDetalle(
                    medicamento = medicamento,
                    horas = horasDe(alarmasDelMedicamento),
                    onReponer = { pastillas ->
                        scope.launch { dao.reponer(medicamento.id, pastillas) }
                    },
                    onEditar = onEditar,
                    onSuspender = {
                        //el recordatorio que ya llego tampoco tiene que quedar en la barra
                        alarmasDelMedicamento.forEach {
                            AlarmScheduler.cancelar(appContext, it.id)
                            RecordatorioReceiver.quitarNotificacion(appContext, it.id)
                        }
                        scope.launch {
                            withContext(NonCancellable) { dao.suspender(medicamento.id, Fechas.hoyIso()) }
                        }
                    },
                    onReanudar = {
                        scope.launch {
                            withContext(NonCancellable) {
                                dao.reanudar(medicamento.id).forEach { AlarmScheduler.programar(appContext, it) }
                            }
                        }
                    },
                    onEliminar = {
                        alarmasDelMedicamento.forEach {
                            AlarmScheduler.cancelar(appContext, it.id)
                        }
                        scope.launch {
                            withContext(NonCancellable) {
                                dao.delete(medicamento)
                                medicamento.documentoUri?.let { Documentos.borrar(it) }
                            }
                        }
                        onVolver()
                    }
                )
            }
        }

        else -> ListaMedicamentos(
            //espera tambien a las alarmas para no mostrar "Sin recordatorio" un instante
            medicamentos = if (alarmas == null) null else medicamentos,
            alarmas = alarmas.orEmpty(),
            onVerDetalle = onVerDetalle,
            onAgregar = onAgregar
        )
    }
}

@Composable
private fun ListaMedicamentos(
    medicamentos: List<Medicamento>?,
    alarmas: List<Alarma>,
    onVerDetalle: (Long) -> Unit,
    onAgregar: () -> Unit
) {
    val lleno = (medicamentos?.size ?: 0) >= MAX_MEDICAMENTOS_POR_PACIENTE
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            //los de un suspendido no suenan, no hace falta pedir permisos por ellos
            if (alarmas.any { it.activo }) AvisoRecordatorios()
            if (medicamentos != null && medicamentos.isEmpty()) {
                Text(
                    "Todavía no hay medicamentos. Agregue el primero con el botón de abajo.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            //los suspendidos van al final, asi arriba queda solo lo que se esta tomando
            val (activos, suspendidos) = medicamentos.orEmpty().partition { it.suspendidoDesde == null }
            activos.forEach { medicamento ->
                TarjetaMedicamento(
                    medicamento = medicamento,
                    horas = horasDe(alarmas.filter { it.medicamentoId == medicamento.id }),
                    onClick = { onVerDetalle(medicamento.id) }
                )
            }
            if (suspendidos.isNotEmpty()) {
                Text(
                    "Suspendidos",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
                suspendidos.forEach { medicamento ->
                    TarjetaMedicamento(
                        medicamento = medicamento,
                        horas = horasDe(alarmas.filter { it.medicamentoId == medicamento.id }),
                        onClick = { onVerDetalle(medicamento.id) }
                    )
                }
            }
        }
        if (lleno) {
            Text(
                "Llegó al máximo de $MAX_MEDICAMENTOS_POR_PACIENTE medicamentos.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        //fijo abajo para que siempre se vea aunque la lista sea larga
        BotonAgregar(
            texto = "Agregar medicamento",
            habilitado = medicamentos != null && !lleno,
            onClick = onAgregar
        )
    }
}

@Composable
private fun TarjetaMedicamento(medicamento: Medicamento, horas: List<Int>, onClick: () -> Unit) {
    TarjetaLista(onClick) {
        NombreYDosis(medicamento, MaterialTheme.typography.titleMedium)
        val suspendidoDesde = medicamento.suspendidoDesde
        if (suspendidoDesde != null) {
            //sin horas ni pastillas: mientras esta suspendido no suena ni se descuenta
            Text(
                textoSuspendido(suspendidoDesde),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text(
                textoHorarios(horas),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            medicamento.cantidad?.let { cantidad ->
                TextoPastillas(cantidad, medicamento.unidadesPorToma, horas.size)
            }
        }
    }
}

//pastillas que quedan, el aviso va en texto y no solo en rojo, para quien no distingue el color
@Composable
internal fun TextoPastillas(cantidad: Int, unidadesPorToma: Int, tomasPorDia: Int, enDetalle: Boolean = false) {
    val dias = ReglasPastillas.diasRestantes(cantidad, unidadesPorToma, tomasPorDia)
    val pocas = ReglasPastillas.quedanPocas(dias)
    Text(
        //el detalle lo muestra bajo el titulo Pastillas, ahi no se repite la palabra
        if (enDetalle) "Quedan ${ReglasPastillas.textoCantidad(cantidad, dias)}"
        else ReglasPastillas.textoRestantes(cantidad, dias),
        style = MaterialTheme.typography.bodyMedium,
        color = if (pocas) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    )
    if (pocas) {
        Text(
            "Reponga pronto",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.error
        )
    }
}

//"2026-12-15" -> "Suspendido desde el 15/12/2026"
internal fun textoSuspendido(desde: String): String = "Suspendido desde el ${Fechas.isoAVisible(desde)}"

//horas de los recordatorios, ordenadas
internal fun horasDe(alarmas: List<Alarma>): List<Int> = alarmas.mapNotNull { it.hora }.sorted()

//[480, 1200] -> "A las 08:00 y 20:00"
internal fun textoHorarios(horas: List<Int>): String {
    val textos = horas.map { Fechas.minutosAHora(it) }
    return when (textos.size) {
        0 -> "Sin recordatorio"
        1 -> "A las ${textos[0]}"
        else -> "A las " + textos.dropLast(1).joinToString(", ") + " y " + textos.last()
    }
}