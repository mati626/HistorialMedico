package com.example.historialmedico.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import com.example.historialmedico.security.PinManager
import com.example.historialmedico.security.ReglasIntentos
import com.example.historialmedico.security.ReglasPin
import com.example.historialmedico.ui.historial.BarraVolver
import com.example.historialmedico.ui.historial.BloqueDetalle
import com.example.historialmedico.ui.theme.Tono
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

//dos confirmaciones: el PIN, para que solo el dueño pueda, y un ultimo aviso antes de borrar
@Composable
fun BorrarDatosScreen(
    pinManager: PinManager,
    modifier: Modifier = Modifier,
    onBorrar: () -> Unit,
    onVolver: () -> Unit
) {
    val scope = rememberCoroutineScope()
    //remember y no rememberSaveable: ni el PIN ni la confirmacion se guardan al recrear la pantalla
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var verificando by remember { mutableStateOf(false) }
    var confirmando by remember { mutableStateOf(false) }
    var espera by rememberEsperaPin(pinManager)
    val mensaje = if (espera > 0L) "Demasiados intentos. ${ReglasIntentos.texto(espera)}" else error

    fun verificar() {
        if (verificando || espera > 0L) return
        error = ReglasPin.errorDeLargo(pin)
        if (error != null) return
        verificando = true
        scope.launch {
            //el hash tarda a proposito: fuera del hilo principal para no congelar la pantalla
            val correcto = withContext(Dispatchers.Default) { pinManager.intentarPin(pin) }
            verificando = false
            if (correcto) {
                confirmando = true
            } else {
                espera = pinManager.esperaRestante()
                error = "PIN incorrecto"
            }
        }
    }

    fun volver() {
        if (!verificando) onVolver()
    }

    BackHandler { volver() }
    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        BarraVolver(
            titulo = "Borrar todos los datos",
            onVolver = { volver() },
            icono = rememberVectorPainter(Icons.Filled.Delete),
            tono = Tono(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.error)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BloqueDetalle("Se borra todo lo guardado en esta aplicación") {
                listOf(
                    "Los pacientes y sus fichas",
                    "Medicamentos, horas médicas, exámenes y presión arterial",
                    "Documentos escaneados y recordatorios",
                    "Su PIN"
                ).forEach { Text("• $it", style = MaterialTheme.typography.bodyLarge) }
            }
            Text(
                "No se puede deshacer y la aplicación quedará como recién instalada. " +
                        "Si quiere conservar el historial, compártalo antes en PDF desde la pestaña Compartir de cada paciente.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            CampoPin(
                valor = pin,
                onValorChange = {
                    pin = it
                    error = null
                },
                etiqueta = "Ingrese su PIN para continuar",
                error = mensaje,
                onListo = { verificar() }
            )
            Button(
                onClick = { verificar() },
                enabled = !verificando && espera == 0L,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                //heightIn y no height: con letra grande el boton crece y el texto no se corta
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
            ) {
                Text(if (verificando) "Verificando..." else "Borrar todos los datos")
            }
        }
    }

    if (confirmando) {
        AlertDialog(
            onDismissRequest = { confirmando = false },
            title = { Text("¿Borrar todos los datos?") },
            text = { Text("Es la última confirmación. Todos los pacientes y su historial se borrarán y no se podrán recuperar.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmando = false
                        onBorrar()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Borrar todo") }
            },
            dismissButton = {
                TextButton(onClick = { confirmando = false }) { Text("Cancelar") }
            }
        )
    }
}

//mientras se borra no se muestra nada mas, asi no se alcanza a tocar un dato que se esta borrando
@Composable
fun BorrandoDatosScreen(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator()
            Text("Borrando los datos...", style = MaterialTheme.typography.bodyLarge)
        }
    }
}
