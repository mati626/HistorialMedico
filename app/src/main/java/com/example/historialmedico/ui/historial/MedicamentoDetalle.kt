package com.example.historialmedico.ui.historial

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.historialmedico.data.Medicamento
import com.example.historialmedico.data.ReglasPastillas
import com.example.historialmedico.util.Documentos

//pantalla de un medicamento, eliminar esta aqui y no en la lista para no borrar por error
@Composable
fun MedicamentoDetalle(
    medicamento: Medicamento,
    horas: List<Int>,
    onReponer: (pastillas: Int) -> Unit,
    onEditar: () -> Unit,
    onSuspender: () -> Unit,
    onReanudar: () -> Unit,
    onEliminar: () -> Unit
) {
    val context = LocalContext.current
    var reponiendo by rememberSaveable { mutableStateOf(false) }
    var confirmarSuspender by rememberSaveable { mutableStateOf(false) }
    var confirmarEliminar by rememberSaveable { mutableStateOf(false) }
    val suspendidoDesde = medicamento.suspendidoDesde

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NombreYDosis(medicamento, MaterialTheme.typography.headlineSmall)
        if (suspendidoDesde != null) {
            BloqueDetalle("Estado") {
                Text(textoSuspendido(suspendidoDesde), style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Sus recordatorios no suenan y no aparece en Hoy ni en la información de emergencia.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        BloqueDetalle("Recordatorios") {
            Text(textoHorarios(horas), style = MaterialTheme.typography.bodyLarge)
        }
        //solo los que tienen recordatorio llevan la cuenta, porque solo esas tomas se marcan en Hoy
        if (horas.isNotEmpty()) {
            BloqueDetalle("Pastillas") {
                val cantidad = medicamento.cantidad
                if (cantidad == null) {
                    Text("No se lleva la cuenta.", style = MaterialTheme.typography.bodyLarge)
                } else {
                    TextoPastillas(cantidad, medicamento.unidadesPorToma, horas.size, enDetalle = true)
                    val unidades = medicamento.unidadesPorToma
                    Text(
                        "$unidades ${if (unidades == 1) "pastilla" else "pastillas"} por toma",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = { reponiendo = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(if (cantidad == null) "Contar pastillas" else "Reponer")
                }
            }
        }
        val receta = medicamento.documentoUri
        if (receta != null) {
            OutlinedButton(
                onClick = { Documentos.abrir(context, receta) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Ver receta")
            }
        } else {
            Text(
                "Sin receta escaneada. Puede agregarla con Editar medicamento.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        //suspender en vez de eliminar: deja de sonar pero sigue en el historial y en el PDF
        OutlinedButton(
            onClick = { if (suspendidoDesde != null) onReanudar() else confirmarSuspender = true },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text(if (suspendidoDesde != null) "Reanudar medicamento" else "Suspender medicamento")
        }
        BotonEditar("Editar medicamento", onEditar)
        BotonEliminar("Eliminar medicamento") { confirmarEliminar = true }
    }
    if (confirmarSuspender) {
        AlertDialog(
            onDismissRequest = { confirmarSuspender = false },
            title = { Text("¿Suspender ${medicamento.nombre}?") },
            text = {
                Text(
                    "Sus recordatorios dejan de sonar y no aparece en Hoy ni en la información de emergencia. " +
                            "Se mantiene en el historial y puede reanudarlo cuando quiera."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmarSuspender = false
                    onSuspender()
                }) { Text("Suspender") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarSuspender = false }) { Text("Cancelar") }
            }
        )
    }
    if (reponiendo) {
        ReponerDialog(
            medicamento = medicamento,
            onConfirmar = { pastillas ->
                onReponer(pastillas)
                reponiendo = false
            },
            onCancelar = { reponiendo = false }
        )
    }

    if (confirmarEliminar) {
        ConfirmarEliminar(
            titulo = "¿Eliminar ${medicamento.nombre}?",
            texto = if (medicamento.documentoUri != null) {
                "También se borran sus recordatorios y la receta escaneada. No se puede deshacer."
            } else {
                "También se borran sus recordatorios. No se puede deshacer."
            },
            onConfirmar = {
                confirmarEliminar = false
                onEliminar()
            },
            onCancelar = { confirmarEliminar = false }
        )
    }
}

@Composable
private fun ReponerDialog(
    medicamento: Medicamento,
    onConfirmar: (pastillas: Int) -> Unit,
    onCancelar: () -> Unit
) {
    var texto by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    //la primera vez se cuentan las que tiene, despues se suman las que compro
    val contando = medicamento.cantidad == null

    AlertDialog(
        onDismissRequest = onCancelar,
        title = {
            Text(
                if (contando) "Contar pastillas de ${medicamento.nombre}"
                else "Reponer ${medicamento.nombre}"
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = texto,
                    onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) texto = it },
                    label = { Text(if (contando) "Pastillas que tiene" else "Pastillas que compró") },
                    isError = error != null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val pastillas = texto.toIntOrNull()
                val errorCantidad = ReglasPastillas.validarCantidad(
                    pastillas,
                    actual = medicamento.cantidad ?: 0
                )
                when {
                    errorCantidad != null -> error = errorCantidad
                    pastillas != null -> onConfirmar(pastillas)
                }
            }) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) { Text("Cancelar") }
        }
    )
}