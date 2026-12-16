package com.example.historialmedico.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.core.content.FileProvider
import com.example.historialmedico.security.SalidaInterna
import com.google.mlkit.vision.documentscanner.GmsDocumentScanner
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

object Documentos {
    fun crearEscaner(): GmsDocumentScanner = GmsDocumentScanning.getClient(
        GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(false)
            .setPageLimit(1)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()
    )

    //abre el escaner; si no se puede, avisa con onError
    fun abrirEscaner(
        context: Context,
        escaner: GmsDocumentScanner,
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        onError: () -> Unit
    ) {
        val activity = buscarActivity(context)
        if (activity == null) {
            onError()
            return
        }
        escaner.getStartScanIntent(activity)
            .addOnSuccessListener {
                SalidaInterna.marcar()
                launcher.launch(IntentSenderRequest.Builder(it).build())
            }
            .addOnFailureListener { onError() }
    }

    //copia el escaneo del ML kit al almacenamiento interno (queda en cache y android puede borrarlo)
    suspend fun guardar(context: Context, uriEscaneo: String): String? =
        withContext(Dispatchers.IO) {
            val carpeta = carpeta(context)
            carpeta.mkdirs()
            val destino = File(carpeta, "${UUID.randomUUID()}.jpg")
            try {
                context.contentResolver.openInputStream(Uri.parse(uriEscaneo))?.use { entrada ->
                    destino.outputStream().use { salida ->
                        entrada.copyTo(salida)
                    }
                } ?: throw IOException("No se pudo abrir el escaneo")
                archivo(uriEscaneo)?.delete()
                Uri.fromFile(destino).toString()
            } catch (e: IOException) {
                destino.delete()
                null
            }
        }

    suspend fun borrar(uriDocumento: String) {
        withContext(Dispatchers.IO) { archivo(uriDocumento)?.delete() }
    }

    //escaneos que quedaron sin registro, por ejemplo al salir de un formulario sin guardar
    suspend fun borrarHuerfanos(context: Context, enUso: List<String>) {
        withContext(Dispatchers.IO) {
            val archivos = carpeta(context).listFiles()?.toList() ?: return@withContext
            huerfanos(archivos, enUso, System.currentTimeMillis()).forEach { it.delete() }
        }
    }

    //los de la ultima hora no: pueden estar en un formulario abierto o en un guardado que aun no termina
    internal fun huerfanos(archivos: List<File>, enUso: List<String>, ahora: Long): List<File> {
        //se compara por nombre, la ruta guardada puede empezar distinto (/data/user/0 o /data/data)
        val nombresEnUso = enUso.map { it.substringAfterLast('/') }.toSet()
        return archivos.filter {
            it.isFile && it.name !in nombresEnUso && it.lastModified() < ahora - MARGEN_HUERFANOS
        }
    }

    private const val MARGEN_HUERFANOS = 60 * 60 * 1000L

    //todos los escaneos, al borrar todos los datos
    suspend fun borrarTodos(context: Context) {
        withContext(Dispatchers.IO) { carpeta(context).deleteRecursively() }
    }

    //el respaldo la copia completa y al restaurar la reemplaza
    internal fun carpeta(context: Context) = File(context.filesDir, "documentos")

    //abre la imagen con la app del telefono o avisa si ya no esta
    fun abrir(context: Context, uriDocumento: String) {
        val archivo = archivo(uriDocumento)
        if (archivo == null || !archivo.exists()) {
            Toast.makeText(context, "El documento ya no está disponible", Toast.LENGTH_SHORT).show()
            return
        }
        val contentUri = FileProvider.getUriForFile(
            context, "${context.packageName}.fileprovider", archivo
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "image/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(intent)
            SalidaInterna.marcar()
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "No hay una app para ver imágenes", Toast.LENGTH_SHORT).show()
        }
    }

    private fun archivo(uriDocumento: String): File? =
        Uri.parse(uriDocumento).path?.let { File(it) }

    //el context puede venir envuelto: se desenvuelve hasta llegar a activity
    private tailrec fun buscarActivity(context: Context): Activity? = when (context) {
        is Activity -> context
        is ContextWrapper ->
            buscarActivity(context.baseContext)

        else -> null
    }
}