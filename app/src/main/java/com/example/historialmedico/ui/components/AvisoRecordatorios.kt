package com.example.historialmedico.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.historialmedico.alarms.AlarmScheduler
import com.example.historialmedico.alarms.PermisosRecordatorios
import com.example.historialmedico.ui.historial.IconoConFondo
import com.example.historialmedico.ui.theme.Tono
import kotlinx.coroutines.launch

//solo aparece si falta algo para que los recordatorios lleguen a tiempo
@Composable
fun AvisoRecordatorios(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var notificaciones by remember {
        mutableStateOf(PermisosRecordatorios.notificacionesActivas(context))
    }
    var bateria by remember {
        mutableStateOf(PermisosRecordatorios.bateriaSinRestriccion(context))
    }
    val scope = rememberCoroutineScope()
    //al volver de los ajustes se revisa de nuevo
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val recienConcedida = !bateria && PermisosRecordatorios.bateriaSinRestriccion(context)
        notificaciones = PermisosRecordatorios.notificacionesActivas(context)
        bateria = PermisosRecordatorios.bateriaSinRestriccion(context)
        if (recienConcedida) scope.launch { AlarmScheduler.volverExactas(context.applicationContext) }
    }
    if (notificaciones && bateria) return

    //tarjeta blanca como las demas, el icono en rojo suave dice que hay algo que revisar
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(modifier = Modifier.padding(16.dp)) {
            IconoConFondo(
                rememberVectorPainter(Icons.Filled.Notifications),
                Tono(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer),
                tamano = 40.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Sus recordatorios podrían no llegar a tiempo",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
                if (!notificaciones) {
                    Text(
                        "Las notificaciones están desactivadas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = { PermisosRecordatorios.abrirAjustesNotificaciones(context) }) {
                        Text("Activar notificaciones")
                    }
                }
                if (!bateria) {
                    Text(
                        "El ahorro de batería puede atrasarlos o retenerlos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = { PermisosRecordatorios.pedirBateriaSinRestriccion(context) }) {
                        Text("Quitar la restricción")
                    }
                }
            }
        }
    }
}