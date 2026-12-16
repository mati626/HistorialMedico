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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.historialmedico.data.Alarma
import com.example.historialmedico.data.Vacuna
import com.example.historialmedico.util.Fechas

//pantalla de una vacuna, eliminar esta aqui y no en la lista para no borrar por error
@Composable
fun VacunaDetalle(
    vacuna: Vacuna,
    alarma: Alarma?,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
    val ahora = rememberAhora()
    var confirmarEliminar by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            vacuna.nombre,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        BloqueDetalle("Dosis") {
            Text(vacuna.dosis.etiqueta, style = MaterialTheme.typography.bodyLarge)
        }
        BloqueDetalle("Fecha de vacunación") {
            Text(Fechas.isoAVisible(vacuna.fecha), style = MaterialTheme.typography.bodyLarge)
        }
        BloqueDetalle("Lugar") {
            Text(vacuna.lugar ?: "Sin registrar", style = MaterialTheme.typography.bodyLarge)
        }
        BloqueDetalle("Próxima dosis") {
            Text(
                vacuna.proximaDosis?.let { Fechas.isoAVisible(it) } ?: "No tiene otra dosis anotada",
                style = MaterialTheme.typography.bodyLarge
            )
        }
        if (vacuna.proximaDosis != null) {
            BloqueDetalle("Recordatorio de la próxima dosis") {
                Text(textoRecordatorio(alarma, ahora), style = MaterialTheme.typography.bodyLarge)
            }
        }
        BotonEditar("Editar vacuna", onEditar)
        BotonEliminar("Eliminar vacuna") { confirmarEliminar = true }
    }

    if (confirmarEliminar) {
        ConfirmarEliminar(
            titulo = "¿Eliminar la vacuna ${vacuna.nombre}?",
            texto = if (alarma != null) {
                "También se borra el recordatorio de la próxima dosis. No se puede deshacer."
            } else {
                "No se puede deshacer."
            },
            onConfirmar = {
                confirmarEliminar = false
                onEliminar()
            },
            onCancelar = { confirmarEliminar = false }
        )
    }
}
