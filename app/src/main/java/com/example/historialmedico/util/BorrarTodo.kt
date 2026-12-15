package com.example.historialmedico.util

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import com.example.historialmedico.alarms.AlarmScheduler
import com.example.historialmedico.data.AppDataBase
import com.example.historialmedico.security.PinManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object BorrarTodo {
    //deja la app como recien instalada. el PIN va al final: si la app se cierra a la mitad,
    //quedan datos con PIN o nada, nunca datos sin PIN
    //la clave de la base no se borra, la base queda vacia y se sigue usando
    suspend fun borrar(context: Context, database: AppDataBase, pinManager: PinManager) {
        withContext(Dispatchers.IO) {
            //las alarmas del sistema no estan en la base, se cancelan antes de perder sus id
            database.alarmaDao().getTodosLosIds().forEach { AlarmScheduler.cancelar(context, it) }
            NotificationManagerCompat.from(context).cancelAll()
            database.clearAllTables()
            Documentos.borrarTodos(context)
            //pdf temporales y escaneos que no se alcanzaron a copiar
            context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
            pinManager.borrar()
        }
    }
}
