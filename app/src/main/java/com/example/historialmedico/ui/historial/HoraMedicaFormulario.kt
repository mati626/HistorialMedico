package com.example.historialmedico.ui.historial

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.historialmedico.data.Examen
import com.example.historialmedico.data.HoraMedica
import com.example.historialmedico.data.Paciente
import com.example.historialmedico.data.ReglasAsistencia
import com.example.historialmedico.data.ReglasExamen
import com.example.historialmedico.ui.components.SelectorFechaHoraDialog
import com.example.historialmedico.util.Fechas
import com.example.historialmedico.util.ReglasTexto
import com.example.historialmedico.util.ReglasTexto.CampoTexto

//cuanto antes de la consulta llega el recordatorio
internal enum class Anticipacion(val minutos: Int, val etiqueta: String) {
    TREINTA_MINUTOS(30, "30 minutos antes"),
    UNA_HORA(60, "1 hora antes"),
    DOS_HORAS(120, "2 horas antes"),
    UN_DIA(1440, "1 día antes")
}

//la anticipacion no se guarda, sale de la diferencia entre la consulta y su recordatorio
private fun anticipacionDe(fechaHora: Long, recordatorioMillis: Long): Anticipacion? =
    Anticipacion.entries.firstOrNull { it.minutos * 60_000L == fechaHora - recordatorioMillis }

//formulario aparte para agregar o editar, guardar lo hace la lista que sigue abierta al cerrarlo
@Composable
fun HoraMedicaFormulario(
    paciente: Paciente,
    //null = hora nueva, si no, se edita esta
    inicial: HoraMedica? = null,
    //el recordatorio que ya tenia, si no cambia se deja como estaba
    recordatorioInicial: Long? = null,
    //examenes pedidos en esta consulta, al moverla tienen que seguir siendo validos
    examenesPedidos: List<Examen> = emptyList(),
    onGuardar: (horaMedica: HoraMedica, recordatorioMillis: Long?) -> Unit
) {
    var especialidad by rememberSaveable { mutableStateOf(inicial?.especialidad.orEmpty()) }
    var lugar by rememberSaveable { mutableStateOf(inicial?.lugar.orEmpty()) }
    var fechaHora by rememberSaveable { mutableStateOf(inicial?.fechaHora) }
    val anticipacionInicial = if (inicial != null && recordatorioInicial != null) {
        anticipacionDe(inicial.fechaHora, recordatorioInicial)
    } else {
        null
    }
    var anticipacion by rememberSaveable { mutableStateOf(anticipacionInicial) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var mostrarSelectorFechaHora by remember { mutableStateOf(false) }
    var menuRecordatorioAbierto by remember { mutableStateOf(false) }
    //evita guardar dos veces si se toca Guardar dos veces seguidas
    var guardado by remember { mutableStateOf(false) }
    //distinto de lo que tenia al abrir: se pregunta antes de salir sin guardar
    AvisarCambios(
        especialidad != inicial?.especialidad.orEmpty() ||
                lugar != inicial?.lugar.orEmpty() ||
                fechaHora != inicial?.fechaHora ||
                anticipacion != anticipacionInicial
    )

    fun guardar() {
        if (guardado) return
        val ahora = System.currentTimeMillis()
        val fechaHoraElegida = fechaHora
        val anticipacionElegida = anticipacion
        val recordatorio = if (fechaHoraElegida != null && anticipacionElegida != null) {
            fechaHoraElegida - anticipacionElegida.minutos * 60_000L
        } else {
            null
        }
        error = ReglasTexto.validar(especialidad, CampoTexto.ESPECIALIDAD)
            ?: ReglasTexto.validar(lugar, CampoTexto.LUGAR)
                    ?: when {
                fechaHoraElegida == null -> "Elija la fecha y la hora"
                //si no cambio se deja aunque ya haya pasado, asi se puede corregir una consulta antigua
                recordatorio != null && recordatorio != recordatorioInicial && recordatorio <= ahora ->
                    "Ese recordatorio ya pasó: elija una anticipación menor o quítelo"
                else -> ReglasExamen.validarMoverConsulta(fechaHoraElegida, examenesPedidos, ahora)
            }
        if (error != null || fechaHoraElegida == null) return
        guardado = true
        onGuardar(
            HoraMedica(
                //al editar se mantiene el id, asi Room actualiza la misma hora
                id = inicial?.id ?: 0,
                pacienteId = paciente.id,
                especialidad = ReglasTexto.normalizar(especialidad),
                fechaHora = fechaHoraElegida,
                lugar = ReglasTexto.normalizar(lugar),
                //el formulario no la muestra, se conserva salvo que la consulta pase al futuro
                asistio = ReglasAsistencia.alGuardar(fechaHoraElegida, inicial?.asistio, ahora)
            ),
            recordatorio
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = especialidad,
            onValueChange = { if (it.length <= CampoTexto.ESPECIALIDAD.maximo) especialidad = it },
            label = { Text("Especialidad") },
            supportingText = { Text("${especialidad.length}/${CampoTexto.ESPECIALIDAD.maximo}") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = lugar,
            onValueChange = { if (it.length <= CampoTexto.LUGAR.maximo) lugar = it },
            label = { Text("Lugar") },
            supportingText = { Text("${lugar.length}/${CampoTexto.LUGAR.maximo}") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedButton(
            onClick = { mostrarSelectorFechaHora = true },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text(
                fechaHora?.let { "Fecha y hora: ${Fechas.fechaHoraVisible(it)}" }
                    ?: "Elegir fecha y hora"
            )
        }
        Box {
            OutlinedButton(
                onClick = { menuRecordatorioAbierto = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Recordatorio: ${anticipacion?.etiqueta ?: "sin recordatorio"}")
            }
            DropdownMenu(
                expanded = menuRecordatorioAbierto,
                onDismissRequest = { menuRecordatorioAbierto = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Sin recordatorio") },
                    onClick = {
                        anticipacion = null
                        menuRecordatorioAbierto = false
                    }
                )
                Anticipacion.entries.forEach { opcion ->
                    DropdownMenuItem(
                        text = { Text(opcion.etiqueta) },
                        onClick = {
                            anticipacion = opcion
                            menuRecordatorioAbierto = false
                        }
                    )
                }
            }
        }
        //el error va justo sobre el boton, donde se esta mirando al tocar Guardar
        error?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Button(
            onClick = { guardar() },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
        ) {
            Text(if (inicial == null) "Guardar hora médica" else "Guardar cambios")
        }
    }

    if (mostrarSelectorFechaHora) {
        SelectorFechaHoraDialog(
            onConfirmar = {
                fechaHora = it
                mostrarSelectorFechaHora = false
            },
            onCancelar = { mostrarSelectorFechaHora = false },
            inicial = fechaHora
        )
    }
}