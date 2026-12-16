package com.example.historialmedico.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase.CONFLICT_ABORT
import android.net.Uri
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import net.zetetic.database.DatabaseErrorHandler
import net.zetetic.database.sqlcipher.SQLiteDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.io.File
import java.io.IOException
import java.io.InputStream

enum class ErrorRespaldo(val mensaje: String) {
    CONTRASENA("La contraseña no es correcta o el archivo no es un respaldo de Historial Médico."),
    VERSION_NUEVA("Este respaldo es de una versión más nueva de la aplicación. Actualícela e intente de nuevo.")
}

//el respaldo es una base SQLCipher con la clave sacada de la contraseña: sin ella no se puede abrir
//tiene las mismas tablas de la app y dos propias con la marca del respaldo y los documentos escaneados
object Respaldo {
    private const val TABLA_INFO = "respaldo_info"
    private const val TABLA_DOCUMENTOS = "respaldo_documentos"
    private const val MARCA = "historial-medico"
    //la primera version de la base que tiene respaldos
    private const val VERSION_MINIMA = 13
    //android no lee filas de mas de 2 MB y una foto puede pesar mas, por eso se guarda en trozos
    private const val TROZO = 512 * 1024
    //un respaldo malicioso no puede escribir fuera de la carpeta de documentos
    private val NOMBRE_VALIDO = Regex("^[A-Za-z0-9_-]+\\.[A-Za-z0-9]+$")

    //crea el respaldo en [destino], un archivo temporal que despues se copia donde la persona eligio
    fun crear(context: Context, base: AppDataBase, carpetaDocumentos: File, destino: File, contrasena: String) {
        SQLiteDatabase.deleteDatabase(destino)
        //Room crea las tablas de la version actual, asi el respaldo se abre igual que la base de la app
        val respaldo = abrirConRoom(context, destino, contrasena)
        try {
            val salida = respaldo.openHelper.writableDatabase
            salida.execSQL("CREATE TABLE $TABLA_INFO (clave TEXT PRIMARY KEY NOT NULL, valor TEXT NOT NULL)")
            salida.execSQL("INSERT INTO $TABLA_INFO VALUES ('app', ?)", arrayOf(MARCA))
            salida.execSQL(
                "CREATE TABLE $TABLA_DOCUMENTOS (nombre TEXT NOT NULL, parte INTEGER NOT NULL, " +
                    "datos BLOB NOT NULL, PRIMARY KEY (nombre, parte))"
            )
            var documentos = emptyList<String>()
            //dentro de una transaccion de la app: nadie cambia los datos mientras se copian
            base.runInTransaction(Runnable {
                val origen = base.openHelper.writableDatabase
                salida.beginTransaction()
                try {
                    copiarTablas(origen, salida)
                    salida.setTransactionSuccessful()
                } finally {
                    salida.endTransaction()
                }
                documentos = nombresDocumentos(origen)
            })
            guardarDocumentos(carpetaDocumentos, documentos, salida)
        } finally {
            respaldo.close()
        }
    }

    //revisa la contraseña, la marca y la version sin tocar los datos de la app
    fun revisar(archivo: File, contrasena: String, versionActual: Int): ErrorRespaldo? {
        System.loadLibrary("sqlcipher")
        return try {
            //sin manejador propio, android borra el archivo si no lo puede abrir
            SQLiteDatabase.openDatabase(
                archivo.path, clave(contrasena), null, SQLiteDatabase.OPEN_READONLY,
                DatabaseErrorHandler { _, _ -> }, null
            ).use { respaldo ->
                val marca = respaldo.rawQuery("SELECT valor FROM $TABLA_INFO WHERE clave = 'app'", null)
                    .use { if (it.moveToFirst()) it.getString(0) else null }
                when {
                    marca != MARCA || respaldo.version < VERSION_MINIMA -> ErrorRespaldo.CONTRASENA
                    respaldo.version > versionActual -> ErrorRespaldo.VERSION_NUEVA
                    else -> null
                }
            }
        } catch (e: SQLException) {
            ErrorRespaldo.CONTRASENA
        }
    }

    //reemplaza todos los datos por los del respaldo en una sola transaccion: si algo falla quedan los de antes
    //devuelve false si los datos se restauraron pero los documentos no se pudieron dejar en su carpeta
    fun restaurar(context: Context, base: AppDataBase, archivo: File, contrasena: String, carpetaDocumentos: File): Boolean {
        val nuevos = File(carpetaDocumentos.parentFile, "${carpetaDocumentos.name}_restaurando")
        nuevos.deleteRecursively()
        //si el respaldo es de una version anterior, Room le aplica las migraciones al abrirlo
        val respaldo = abrirConRoom(context, archivo, contrasena)
        try {
            val origen = respaldo.openHelper.writableDatabase
            extraerDocumentos(origen, nuevos)
            base.runInTransaction(Runnable {
                val destino = base.openHelper.writableDatabase
                //las tablas se borran y se copian en cualquier orden, las llaves se revisan al terminar
                destino.execSQL("PRAGMA defer_foreign_keys = ON")
                tablas(destino).forEach { destino.execSQL("DELETE FROM `$it`") }
                copiarTablas(origen, destino)
                corregirRutas(destino, carpetaDocumentos)
            })
        } catch (e: Exception) {
            nuevos.deleteRecursively()
            throw e
        } finally {
            respaldo.close()
        }
        //la base ya cambio, los documentos del respaldo reemplazan a los anteriores
        carpetaDocumentos.deleteRecursively()
        return nuevos.renameTo(carpetaDocumentos)
    }

    private fun clave(contrasena: String): ByteArray = contrasena.toByteArray(Charsets.UTF_8)

    //TRUNCATE y no WAL: al cerrarla todo queda en un solo archivo, listo para copiar
    private fun abrirConRoom(context: Context, archivo: File, contrasena: String): AppDataBase =
        Room.databaseBuilder(context, AppDataBase::class.java, archivo.absolutePath)
            .openHelperFactory(SupportOpenHelperFactory(clave(contrasena)))
            .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
            .build()

    //las tablas de la app, sin las internas de SQLite, Room, android ni las del respaldo
    private fun tablas(base: SupportSQLiteDatabase): List<String> =
        base.query(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' " +
                "AND name NOT LIKE 'respaldo_%' AND name NOT IN ('android_metadata', 'room_master_table')"
        ).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getString(0)) }
        }

    //columna por columna por su nombre, asi no depende del orden de las columnas
    private fun copiarTablas(origen: SupportSQLiteDatabase, destino: SupportSQLiteDatabase) {
        destino.execSQL("PRAGMA defer_foreign_keys = ON")
        tablas(origen).forEach { tabla ->
            origen.query("SELECT * FROM `$tabla`").use { cursor ->
                while (cursor.moveToNext()) destino.insert(tabla, CONFLICT_ABORT, fila(cursor))
            }
        }
    }

    private fun fila(cursor: Cursor): ContentValues = ContentValues().apply {
        for (i in 0 until cursor.columnCount) {
            val columna = cursor.getColumnName(i)
            when (cursor.getType(i)) {
                Cursor.FIELD_TYPE_NULL -> putNull(columna)
                Cursor.FIELD_TYPE_INTEGER -> put(columna, cursor.getLong(i))
                Cursor.FIELD_TYPE_FLOAT -> put(columna, cursor.getDouble(i))
                Cursor.FIELD_TYPE_BLOB -> put(columna, cursor.getBlob(i))
                else -> put(columna, cursor.getString(i))
            }
        }
    }

    //los mismos que usa PacienteDao.getDocumentosEnUso, solo el nombre del archivo
    private fun nombresDocumentos(base: SupportSQLiteDatabase): List<String> =
        base.query(
            "SELECT documentoUri FROM medicamentos WHERE documentoUri IS NOT NULL " +
                "UNION SELECT documentoUri FROM examenes WHERE documentoUri IS NOT NULL"
        ).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getString(0).substringAfterLast('/')) }
        }

    //un documento que ya no esta en el telefono se salta, el registro queda igual que en la app
    private fun guardarDocumentos(carpeta: File, nombres: List<String>, salida: SupportSQLiteDatabase) {
        nombres.filter { NOMBRE_VALIDO.matches(it) }.forEach { nombre ->
            val archivo = File(carpeta, nombre)
            if (!archivo.isFile) return@forEach
            archivo.inputStream().use { entrada ->
                var parte = 0
                while (true) {
                    val trozo = leerTrozo(entrada) ?: break
                    salida.insert(TABLA_DOCUMENTOS, CONFLICT_ABORT, ContentValues().apply {
                        put("nombre", nombre)
                        put("parte", parte++)
                        put("datos", trozo)
                    })
                }
            }
        }
    }

    //read puede entregar menos bytes de los pedidos aunque falten, por eso se repite hasta llenar el trozo
    private fun leerTrozo(entrada: InputStream): ByteArray? {
        val trozo = ByteArray(TROZO)
        var leidos = 0
        while (leidos < TROZO) {
            val n = entrada.read(trozo, leidos, TROZO - leidos)
            if (n < 0) break
            leidos += n
        }
        return if (leidos == 0) null else trozo.copyOf(leidos)
    }

    private fun extraerDocumentos(origen: SupportSQLiteDatabase, carpeta: File) {
        if (!carpeta.mkdirs()) throw IOException("No se pudo crear la carpeta de documentos")
        origen.query("SELECT nombre, datos FROM $TABLA_DOCUMENTOS ORDER BY nombre, parte").use { cursor ->
            while (cursor.moveToNext()) {
                val nombre = cursor.getString(0)
                if (!NOMBRE_VALIDO.matches(nombre)) continue
                File(carpeta, nombre).appendBytes(cursor.getBlob(1))
            }
        }
    }

    //la ruta guardada es la del telefono donde se escaneo, aqui apunta a la carpeta de este
    private fun corregirRutas(base: SupportSQLiteDatabase, carpeta: File) {
        listOf("medicamentos", "examenes").forEach { tabla ->
            val rutas = base.query("SELECT id, documentoUri FROM $tabla WHERE documentoUri IS NOT NULL").use { cursor ->
                buildList { while (cursor.moveToNext()) add(cursor.getLong(0) to cursor.getString(1)) }
            }
            rutas.forEach { (id, ruta) ->
                val nueva = Uri.fromFile(File(carpeta, ruta.substringAfterLast('/'))).toString()
                base.execSQL("UPDATE $tabla SET documentoUri = ? WHERE id = ?", arrayOf<Any>(nueva, id))
            }
        }
    }
}
