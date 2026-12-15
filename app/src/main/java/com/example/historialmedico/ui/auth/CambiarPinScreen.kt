package com.example.historialmedico.ui.auth

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.historialmedico.security.PinManager
import com.example.historialmedico.security.ReglasIntentos
import com.example.historialmedico.security.ReglasPin
import com.example.historialmedico.ui.historial.BarraVolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CambiarPinScreen(
    pinManager: PinManager,
    modifier: Modifier = Modifier,
    onVolver: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    //remember y no rememberSaveable: los PIN no se guardan fuera de la pantalla
    var actual by remember { mutableStateOf("") }
    var nuevo by remember { mutableStateOf("") }
    var confirmacion by remember { mutableStateOf("") }
    var errorActual by remember { mutableStateOf<String?>(null) }
    var errorNuevo by remember { mutableStateOf<String?>(null) }
    var errorConfirmacion by remember { mutableStateOf<String?>(null) }
    var verificando by remember { mutableStateOf(false) }
    //la espera es la misma del bloqueo, los intentos fallidos aqui tambien cuentan alla
    var espera by remember { mutableLongStateOf(pinManager.esperaRestante()) }
    LaunchedEffect(espera) {
        if (espera > 0L) {
            delay(1_000)
            espera = pinManager.esperaRestante()
        }
    }
    val mensajeActual = if (espera > 0L) "Demasiados intentos. ${ReglasIntentos.texto(espera)}" else errorActual

    fun cambiar() {
        if (verificando || espera > 0L) return
        //lo que se revisa sin el PIN actual va primero, asi un error de tipeo no gasta un intento
        errorActual = ReglasPin.errorDeLargo(actual)
        errorNuevo = ReglasPin.errorDeLargo(nuevo) ?: ReglasPin.errorDeIgualAlActual(actual, nuevo)
        errorConfirmacion = ReglasPin.errorDeConfirmacion(nuevo, confirmacion)
        if (errorActual != null || errorNuevo != null || errorConfirmacion != null) return
        verificando = true
        scope.launch {
            //el hash tarda a proposito, NonCancellable: si la app se bloquea a la mitad, el cambio igual termina
            val cambiado = withContext(NonCancellable + Dispatchers.Default) {
                pinManager.cambiarPin(actual, nuevo)
            }
            verificando = false
            if (cambiado) {
                Toast.makeText(context, "PIN cambiado", Toast.LENGTH_SHORT).show()
                onVolver()
            } else {
                espera = pinManager.esperaRestante()
                errorActual = "PIN actual incorrecto"
            }
        }
    }

    //mientras verifica no se sale, asi siempre se ve si el PIN cambio o no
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
        BarraVolver(titulo = "Cambiar PIN", onVolver = { volver() })
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Ingrese su PIN actual y elija uno nuevo. La huella sigue funcionando igual.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            CampoPin(
                valor = actual,
                onValorChange = {
                    actual = it
                    errorActual = null
                    //el aviso de igual al actual puede dejar de ser cierto
                    errorNuevo = null
                },
                etiqueta = "PIN actual",
                error = mensajeActual,
                enfocarAlAbrir = true
            )
            CampoPin(
                valor = nuevo,
                onValorChange = {
                    nuevo = it
                    errorNuevo = null
                    errorConfirmacion = null
                },
                etiqueta = "PIN nuevo (4 a 6 dígitos)",
                error = errorNuevo
            )
            CampoPin(
                valor = confirmacion,
                onValorChange = {
                    confirmacion = it
                    errorConfirmacion = null
                },
                etiqueta = "Confirme el PIN nuevo",
                error = errorConfirmacion,
                onListo = { cambiar() }
            )
            Button(
                onClick = { cambiar() },
                enabled = !verificando && espera == 0L,
                //heightIn y no height: con letra grande el boton crece y el texto no se corta
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
            ) {
                Text(if (verificando) "Verificando..." else "Cambiar PIN")
            }
        }
    }
}
