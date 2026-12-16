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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.historialmedico.data.DosisVacuna
import com.example.historialmedico.data.Paciente
import com.example.historialmedico.data.ReglasVacuna
import com.example.historialmedico.data.Vacuna
import com.example.historialmedico.ui.components.SelectorFechaDialog
import com.example.historialmedico.ui.components.SelectorOpcion
import com.example.historialmedico.util.Fechas
import com.example.historialmedico.util.ReglasTexto
import com.example.historialmedico.util.ReglasTexto.CampoTexto

//cuantos dias antes de la proxima dosis llega el aviso, siempre a las 9:00
internal enum class AvisoVacuna(val dias: Int, val etiqueta: String) {
    MISMO_DIA(0, "El mismo día, a las 9:00"),
    UN_DIA(1, "1 día antes, a las 9:00"),
    UNA_SEMANA(7, "1 semana antes, a las 9:00")
}

//el aviso no se guarda, sale de la diferencia entre la proxima dosis y su recordatorio
private fun avisoDe(proximaDosis: String, recordatorioMillis: Long): AvisoVacuna? =
    AvisoVacuna.entries.firstOrNull { ReglasVacuna.recordatorio(proximaDosis, it.dias) == recordatorioMillis }

//formulario aparte para agregar o editar, guardar lo hace la lista que sigue abierta al cerrarlo
@Composable
fun VacunaFormulario(
    paciente: Paciente,
    //las del paciente, para no registrar dos veces la misma vacuna el mismo dia
    vacunas: List<Vacuna>,
    //null = vacuna nueva, si no, se edita esta
    inicial: Vacuna? = null,
    //el aviso que ya tenia, si no cambia se deja como estaba
    recordatorioInicial: Long? = null,
    onGuardar: (vacuna: Vacuna, recordatorioMillis: Long?) -> Unit
) {
    var nombre by rememberSaveable { mutableStateOf(inicial?.nombre.orEmpty()) }
    var dosis by rememberSaveable { mutableStateOf(inicial?.dosis) }
    var fecha by rememberSaveable { mutableStateOf(inicial?.fecha) }
    var lugar by rememberSaveable { mutableStateOf(inicial?.lugar.orEmpty()) }
    var proxima by rememberSaveable { mutableStateOf(inicial?.proximaDosis) }
    val avisoInicial = inicial?.proximaDosis?.let { dia -> recordatorioInicial?.let { avisoDe(dia, it) } }
    var aviso by rememberSaveable { mutableStateOf(avisoInicial) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var mostrarSelectorFecha by remember { mutableStateOf(false) }
    var mostrarSelectorProxima by remember { mutableStateOf(false) }
    //evita guardar dos veces si se toca Guardar dos veces seguidas
    var guardado by remember { mutableStateOf(false) }
    //distinto de lo que tenia al abrir: se pregunta antes de salir sin guardar
    AvisarCambios(
        nombre != inicial?.nombre.orEmpty() ||
                dosis != inicial?.dosis ||
                fecha != inicial?.fecha ||
                lugar != inicial?.lugar.orEmpty() ||
                proxima != inicial?.proximaDosis ||
                aviso != avisoInicial
    )

    fun guardar() {
        if (guardado) return
        val fechaElegida = fecha
        val dosisElegida = dosis
        val proximaElegida = proxima
        val recordatorio = if (proximaElegida != null) {
            aviso?.let { ReglasVacuna.recordatorio(proximaElegida, it.dias) }
        } else {
            null
        }
        error = ReglasTexto.validar(nombre, CampoTexto.VACUNA)
            ?: (if (dosisElegida == null) "Elija la dosis" else null)
            ?: ReglasVacuna.validarFecha(fechaElegida, Fechas.hoyIso())
            ?: ReglasTexto.validar(lugar, CampoTexto.LUGAR, obligatorio = false)
            ?: ReglasVacuna.validarProxima(fechaElegida, proximaElegida)
            ?: fechaElegida?.let { ReglasVacuna.validarRepetida(nombre, it, vacunas, inicial?.id ?: 0) }
            //si no cambio se deja aunque ya haya pasado, igual que en las horas medicas
            ?: if (recordatorio != null && recordatorio != recordatorioInicial &&
                recordatorio <= System.currentTimeMillis()
            ) {
                "Ese recordatorio ya pasó: elija uno más cercano a la próxima dosis o quítelo"
            } else {
                null
            }
        if (error != null || fechaElegida == null || dosisElegida == null) return
        guardado = true
        onGuardar(
            Vacuna(
                //al editar se mantiene el id, asi Room actualiza la misma vacuna
                id = inicial?.id ?: 0,
                pacienteId = paciente.id,
                nombre = ReglasTexto.normalizar(nombre),
                dosis = dosisElegida,
                fecha = fechaElegida,
                lugar = ReglasTexto.opcional(lugar),
                proximaDosis = proximaElegida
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
            value = nombre,
            onValueChange = { if (it.length <= CampoTexto.VACUNA.maximo) nombre = it },
            label = { Text("Nombre de la vacuna") },
            supportingText = { Text("${nombre.length}/${CampoTexto.VACUNA.maximo}") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        SelectorOpcion(
            etiqueta = "Dosis",
            seleccion = dosis,
            opciones = DosisVacuna.entries,
            texto = { it.etiqueta },
            onElegir = { dosis = it }
        )
        OutlinedButton(
            onClick = { mostrarSelectorFecha = true },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text(fecha?.let { "Vacunado el ${Fechas.isoAVisible(it)}" } ?: "Elegir fecha en que se vacunó")
        }
        OutlinedTextField(
            value = lugar,
            onValueChange = { if (it.length <= CampoTexto.LUGAR.maximo) lugar = it },
            label = { Text("Lugar (opcional)") },
            supportingText = { Text("${lugar.length}/${CampoTexto.LUGAR.maximo}") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedButton(
            onClick = { mostrarSelectorProxima = true },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text(proxima?.let { "Próxima dosis: ${Fechas.isoAVisible(it)}" } ?: "Elegir próxima dosis (opcional)")
        }
        if (proxima != null) {
            TextButton(
                onClick = {
                    proxima = null
                    //sin proxima dosis no hay nada que avisar
                    aviso = null
                }
            ) { Text("Quitar próxima dosis") }
            SelectorAviso(aviso, onElegir = { aviso = it })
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
            Text(if (inicial == null) "Guardar vacuna" else "Guardar cambios")
        }
    }

    if (mostrarSelectorFecha) {
        SelectorFechaDialog(
            onConfirmar = {
                fecha = Fechas.utcMillisAIso(it)
                mostrarSelectorFecha = false
            },
            onCancelar = { mostrarSelectorFecha = false },
            inicial = fecha?.let { Fechas.isoAUtcMillis(it) }
        )
    }
    if (mostrarSelectorProxima) {
        SelectorFechaDialog(
            onConfirmar = {
                proxima = Fechas.utcMillisAIso(it)
                mostrarSelectorProxima = false
            },
            onCancelar = { mostrarSelectorProxima = false },
            inicial = proxima?.let { Fechas.isoAUtcMillis(it) }
        )
    }
}

//igual que el recordatorio de las horas medicas, con "Sin recordatorio" para quitarlo
@Composable
private fun SelectorAviso(aviso: AvisoVacuna?, onElegir: (AvisoVacuna?) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { abierto = true },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text("Recordatorio: ${aviso?.etiqueta ?: "sin recordatorio"}")
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            DropdownMenuItem(
                text = { Text("Sin recordatorio") },
                onClick = {
                    onElegir(null)
                    abierto = false
                }
            )
            AvisoVacuna.entries.forEach { opcion ->
                DropdownMenuItem(
                    text = { Text(opcion.etiqueta) },
                    onClick = {
                        onElegir(opcion)
                        abierto = false
                    }
                )
            }
        }
    }
}
