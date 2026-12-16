package com.example.historialmedico.ui.perfil

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.historialmedico.R
import com.example.historialmedico.data.ReglasRespaldo
import com.example.historialmedico.security.SalidaInterna
import com.example.historialmedico.ui.historial.BarraVolver
import com.example.historialmedico.ui.historial.BloqueDetalle
import com.example.historialmedico.ui.theme.coloresExtra
import com.example.historialmedico.util.Fechas
import com.example.historialmedico.util.Respaldos
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

//crear un respaldo cifrado con una contraseña propia y restaurarlo en este u otro telefono
@Composable
fun RespaldoScreen(modifier: Modifier = Modifier, onVolver: () -> Unit) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    //sigue vivo al cerrar la pantalla, asi un respaldo o una restauracion no se cortan a la mitad
    val scope = rememberCoroutineScope()
    //remember y no rememberSaveable: las contraseñas no se guardan al recrear la pantalla
    var contrasena by remember { mutableStateOf("") }
    var repetida by remember { mutableStateOf("") }
    var errorCrear by remember { mutableStateOf<String?>(null) }
    //el permiso para leer el archivo dura mientras la app esta abierta, por eso tampoco se guarda
    var archivo by remember { mutableStateOf<Uri?>(null) }
    var nombreArchivo by remember { mutableStateOf("") }
    var contrasenaRestaurar by remember { mutableStateOf("") }
    var errorRestaurar by remember { mutableStateOf<String?>(null) }
    var confirmando by remember { mutableStateOf(false) }
    //texto de lo que se esta haciendo, null si no hay nada en curso
    var trabajando by remember { mutableStateOf<String?>(null) }
    var listo by remember { mutableStateOf<String?>(null) }

    val elegirDestino = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { destino ->
        if (destino == null) return@rememberLauncherForActivityResult
        val clave = contrasena
        trabajando = "Creando el respaldo..."
        scope.launch {
            val error = withContext(NonCancellable) { Respaldos.exportar(appContext, destino, clave) }
            trabajando = null
            if (error == null) {
                contrasena = ""
                repetida = ""
                listo = "Respaldo guardado. Anote la contraseña en un lugar seguro: sin ella no se puede restaurar."
            } else {
                errorCrear = error
            }
        }
    }
    val elegirArchivo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { elegido ->
        if (elegido != null) {
            archivo = elegido
            nombreArchivo = nombreVisible(context, elegido)
            errorRestaurar = null
        }
    }

    fun crear() {
        errorCrear = ReglasRespaldo.validarNueva(contrasena, repetida)
        if (errorCrear != null) return
        listo = null
        //el selector de archivos es otra pantalla, al volver no se pide el PIN
        SalidaInterna.marcar()
        elegirDestino.launch(ReglasRespaldo.nombreArchivo(Fechas.hoyIso()))
    }

    fun restaurar() {
        val elegido = archivo ?: return
        val clave = contrasenaRestaurar
        confirmando = false
        listo = null
        trabajando = "Restaurando el respaldo..."
        scope.launch {
            val error = withContext(NonCancellable) { Respaldos.importar(appContext, elegido, clave) }
            trabajando = null
            if (error == null) {
                archivo = null
                contrasenaRestaurar = ""
                listo = "Respaldo restaurado. Los recordatorios ya están programados."
            } else {
                errorRestaurar = error
            }
        }
    }

    fun volver() {
        if (trabajando == null) onVolver()
    }

    BackHandler { volver() }
    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        BarraVolver(
            titulo = "Respaldo de datos",
            onVolver = { volver() },
            icono = painterResource(R.drawable.ic_respaldo),
            tono = MaterialTheme.coloresExtra.azul
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Un respaldo es una copia de todos los pacientes, su historial y los documentos escaneados, " +
                    "protegida con una contraseña. Sirve para pasar los datos a otro teléfono o recuperarlos si pierde este.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            trabajando?.let { texto ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Text(texto, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp))
                }
            }
            listo?.let { texto ->
                BloqueDetalle("Listo") { Text(texto, style = MaterialTheme.typography.bodyLarge) }
            }
            BloqueDetalle("Crear respaldo") {
                CampoContrasena(
                    valor = contrasena,
                    onValorChange = {
                        contrasena = it
                        errorCrear = null
                    },
                    etiqueta = "Contraseña (mínimo ${ReglasRespaldo.MINIMO} caracteres)",
                    error = null,
                    ultimo = false
                )
                CampoContrasena(
                    valor = repetida,
                    onValorChange = {
                        repetida = it
                        errorCrear = null
                    },
                    etiqueta = "Repita la contraseña",
                    error = errorCrear,
                    ultimo = true
                )
                Text(
                    "Anote la contraseña en un lugar seguro. Sin ella nadie puede abrir el respaldo, tampoco usted.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = { crear() },
                    enabled = trabajando == null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                ) { Text("Crear respaldo") }
            }
            BloqueDetalle("Restaurar respaldo") {
                Text(
                    "Reemplaza todos los datos de este teléfono por los del respaldo.",
                    style = MaterialTheme.typography.bodyLarge
                )
                val elegido = archivo
                if (elegido != null) {
                    Text(
                        "Archivo: $nombreArchivo",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = {
                        SalidaInterna.marcar()
                        //sin un tipo propio el archivo puede llegar como cualquier tipo, segun donde se guardo
                        elegirArchivo.launch(arrayOf("*/*"))
                    },
                    enabled = trabajando == null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                ) { Text(if (elegido == null) "Elegir archivo de respaldo" else "Elegir otro archivo") }
                if (elegido != null) {
                    CampoContrasena(
                        valor = contrasenaRestaurar,
                        onValorChange = {
                            contrasenaRestaurar = it
                            errorRestaurar = null
                        },
                        etiqueta = "Contraseña del respaldo",
                        error = errorRestaurar,
                        ultimo = true
                    )
                    Button(
                        onClick = {
                            if (contrasenaRestaurar.isEmpty()) {
                                errorRestaurar = "Escriba la contraseña del respaldo"
                            } else {
                                confirmando = true
                            }
                        },
                        enabled = trabajando == null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                    ) { Text("Restaurar respaldo") }
                }
            }
        }
    }

    if (confirmando) {
        AlertDialog(
            onDismissRequest = { confirmando = false },
            title = { Text("¿Reemplazar todos los datos?") },
            text = {
                Text(
                    "Los pacientes, su historial, los documentos escaneados y los recordatorios de este teléfono " +
                        "se reemplazarán por los del respaldo. No se puede deshacer."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { restaurar() },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Reemplazar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmando = false }) { Text("Cancelar") }
            }
        )
    }
}

//acepta letras, numeros y simbolos hasta el largo maximo, con un boton para ver lo escrito
@Composable
private fun CampoContrasena(
    valor: String,
    onValorChange: (String) -> Unit,
    etiqueta: String,
    error: String?,
    ultimo: Boolean
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = valor,
        onValueChange = { if (it.length <= ReglasRespaldo.MAXIMO) onValorChange(it) },
        label = { Text(etiqueta) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            autoCorrectEnabled = false,
            imeAction = if (ultimo) ImeAction.Done else ImeAction.Next
        ),
        trailingIcon = {
            TextButton(onClick = { visible = !visible }) { Text(if (visible) "Ocultar" else "Mostrar") }
        },
        modifier = Modifier.fillMaxWidth()
    )
}

//el nombre que muestra la carpeta donde se guardo, no la direccion interna del archivo
private fun nombreVisible(context: Context, uri: Uri): String =
    try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
    } catch (e: SecurityException) {
        null
    } ?: "archivo elegido"
