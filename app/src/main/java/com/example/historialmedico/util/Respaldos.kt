package com.example.historialmedico.util

import android.content.Context
import android.database.SQLException
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.app.NotificationManagerCompat
import com.example.historialmedico.alarms.AlarmScheduler
import com.example.historialmedico.data.AppDataBase
import com.example.historialmedico.data.Respaldo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.zetetic.database.sqlcipher.SQLiteDatabase
import java.io.File
import java.io.IOException

//une el respaldo con lo que no esta en la base: el archivo que eligio la persona, las alarmas y las notificaciones
object Respaldos {

    //null si se guardo, si no el mensaje para la persona
    suspend fun exportar(context: Context, destino: Uri, contrasena: String): String? =
        withContext(Dispatchers.IO) {
            val temporal = File(context.cacheDir, "respaldo_nuevo.db")
            try {
                Respaldo.crear(
                    context, AppDataBase.getInstance(context), Documentos.carpeta(context), temporal, contrasena
                )
                val salida = context.contentResolver.openOutputStream(destino)
                    ?: throw IOException("No se pudo abrir el archivo elegido")
                salida.use { temporal.inputStream().use { entrada -> entrada.copyTo(it) } }
                null
            } catch (e: IOException) {
                borrarIncompleto(context, destino)
                "No se pudo guardar el respaldo. Revise que haya espacio e intente de nuevo."
            } catch (e: SQLException) {
                borrarIncompleto(context, destino)
                "No se pudo crear el respaldo. Intente de nuevo."
            } catch (e: SecurityException) {
                borrarIncompleto(context, destino)
                "No se pudo guardar en esa carpeta. Elija otra."
            } catch (e: IllegalStateException) {
                //Room avisa asi si no puede crear las tablas del respaldo
                borrarIncompleto(context, destino)
                "No se pudo crear el respaldo. Intente de nuevo."
            } finally {
                SQLiteDatabase.deleteDatabase(temporal)
            }
        }

    //null si se restauro todo, si no el mensaje para la persona
    suspend fun importar(context: Context, origen: Uri, contrasena: String): String? =
        withContext(Dispatchers.IO) {
            val temporal = File(context.cacheDir, "respaldo_restaurar.db")
            val base = AppDataBase.getInstance(context)
            try {
                val entrada = context.contentResolver.openInputStream(origen)
                    ?: throw IOException("No se pudo abrir el archivo elegido")
                entrada.use { e -> temporal.outputStream().use { e.copyTo(it) } }
                val version = base.openHelper.readableDatabase.version
                Respaldo.revisar(temporal, contrasena, version)?.let { return@withContext it.mensaje }

                //las alarmas del sistema no estan en la base, se cancelan antes de perder sus id
                val anteriores = base.alarmaDao().getTodosLosIds()
                anteriores.forEach { AlarmScheduler.cancelar(context, it) }
                val documentosListos = try {
                    Respaldo.restaurar(context, base, temporal, contrasena, Documentos.carpeta(context))
                } catch (e: SQLException) {
                    //la transaccion se deshizo, quedan los datos y recordatorios de antes
                    AlarmScheduler.reprogramarTodas(context)
                    return@withContext "No se pudo restaurar el respaldo. Sus datos no cambiaron."
                } catch (e: IOException) {
                    AlarmScheduler.reprogramarTodas(context)
                    return@withContext "No se pudo restaurar el respaldo. Revise que haya espacio. Sus datos no cambiaron."
                } catch (e: IllegalStateException) {
                    //Room avisa asi si no puede llevar el respaldo a la version actual
                    AlarmScheduler.reprogramarTodas(context)
                    return@withContext "No se pudo restaurar el respaldo. Sus datos no cambiaron."
                }
                //las notificaciones que ya estaban eran de los datos anteriores
                NotificationManagerCompat.from(context).cancelAll()
                AlarmScheduler.reprogramarTodas(context)
                base.tomasDelDiaDao().actualizarTodos(Fechas.hoyIso())
                if (documentosListos) null
                else "Se restauraron los datos, pero no los documentos escaneados."
            } catch (e: IOException) {
                "No se pudo leer el archivo. Intente de nuevo."
            } catch (e: SecurityException) {
                "No se pudo leer el archivo. Elíjalo de nuevo."
            } finally {
                SQLiteDatabase.deleteDatabase(temporal)
            }
        }

    //un archivo a medias no sirve y podria confundirse con un respaldo bueno
    private fun borrarIncompleto(context: Context, destino: Uri) {
        try {
            DocumentsContract.deleteDocument(context.contentResolver, destino)
        } catch (e: IOException) {
            //ya no existe, no hay nada que borrar
        } catch (e: RuntimeException) {
            //cada proveedor falla distinto, por ejemplo uno que no permite borrar, queda el archivo vacio
        }
    }
}
