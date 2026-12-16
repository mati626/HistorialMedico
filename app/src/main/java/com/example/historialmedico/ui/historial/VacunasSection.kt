package com.example.historialmedico.ui.historial

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.historialmedico.alarms.AlarmScheduler
import com.example.historialmedico.data.AlarmaDao
import com.example.historialmedico.data.Paciente
import com.example.historialmedico.data.Vacuna
import com.example.historialmedico.data.VacunaDao
import com.example.historialmedico.util.Fechas
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

//lista de vacunas, el detalle y el formulario se abren en su propia pantalla
@Composable
fun VacunasSection(
    dao: VacunaDao,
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
    //null hasta que Room responde, asi no aparece "no hay vacunas" por un instante
    val vacunas = remember(paciente.id) { dao.getByPaciente(paciente.id) }
        .collectAsState(initial = null).value
    val alarmas = remember(paciente.id) { alarmaDao.getDeVacunas(paciente.id) }
        .collectAsState(initial = null).value
    //este scope sigue vivo al cerrar el detalle o el formulario, asi guardar o borrar no se corta
    val scope = rememberCoroutineScope()
    val appContext = LocalContext.current.applicationContext

    when {
        agregando -> VacunaFormulario(
            paciente = paciente,
            vacunas = vacunas.orEmpty(),
            inicial = null,
            onGuardar = { vacuna, recordatorio ->
                scope.launch {
                    withContext(NonCancellable) {
                        dao.insertConRecordatorio(vacuna, recordatorio)?.let {
                            AlarmScheduler.programar(appContext, it)
                        }
                    }
                }
                onVolver()
            }
        )

        detalleId != null -> {
            val vacuna = vacunas?.firstOrNull { it.id == detalleId }
            val alarma = alarmas.orEmpty().firstOrNull { it.vacunaId == detalleId }
            when {
                vacunas == null || alarmas == null -> Unit //todavia cargando
                //ya no existe, por ejemplo si se borro y la app se reabrio en el detalle
                //editando en la clave: si estaba editando vuelve dos veces, hasta la lista
                vacuna == null -> LaunchedEffect(detalleId, editando) { onVolver() }
                editando -> VacunaFormulario(
                    paciente = paciente,
                    vacunas = vacunas,
                    inicial = vacuna,
                    recordatorioInicial = alarma?.fechaHoraMillis,
                    onGuardar = { cambiada, recordatorio ->
                        if (recordatorio == alarma?.fechaHoraMillis) {
                            //mismo recordatorio, la alarma queda como estaba aunque ya se haya enviado
                            scope.launch { withContext(NonCancellable) { dao.update(cambiada) } }
                        } else {
                            alarma?.let { AlarmScheduler.cancelar(appContext, it.id) }
                            scope.launch {
                                withContext(NonCancellable) {
                                    dao.updateConRecordatorio(cambiada, alarma, recordatorio)?.let {
                                        AlarmScheduler.programar(appContext, it)
                                    }
                                }
                            }
                        }
                        onVolver()
                    }
                )

                else -> VacunaDetalle(
                    vacuna = vacuna,
                    alarma = alarma,
                    onEditar = onEditar,
                    onEliminar = {
                        alarma?.let { AlarmScheduler.cancelar(appContext, it.id) }
                        scope.launch {
                            withContext(NonCancellable) { dao.delete(vacuna) }
                        }
                        onVolver()
                    }
                )
            }
        }

        else -> ListaVacunas(vacunas, onVerDetalle, onAgregar)
    }
}

@Composable
private fun ListaVacunas(
    vacunas: List<Vacuna>?,
    onVerDetalle: (Long) -> Unit,
    onAgregar: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (vacunas != null && vacunas.isEmpty()) {
                Text(
                    "Todavía no hay vacunas. Agregue la primera con el botón de abajo.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            //el DAO las entrega de la mas antigua a la mas nueva, arriba va la ultima puesta
            vacunas?.asReversed()?.forEach { vacuna ->
                TarjetaVacuna(vacuna, onClick = { onVerDetalle(vacuna.id) })
            }
        }
        BotonAgregar(
            texto = "Agregar vacuna",
            habilitado = vacunas != null,
            onClick = onAgregar
        )
    }
}

@Composable
private fun TarjetaVacuna(vacuna: Vacuna, onClick: () -> Unit) {
    TarjetaLista(onClick) {
        Text(
            vacuna.nombre,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            "${vacuna.dosis.etiqueta}, el ${Fechas.isoAVisible(vacuna.fecha)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        vacuna.proximaDosis?.let {
            Text(
                "Próxima dosis: ${Fechas.isoAVisible(it)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
