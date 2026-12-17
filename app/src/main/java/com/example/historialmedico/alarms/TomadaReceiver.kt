package com.example.historialmedico.alarms

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.historialmedico.R
import com.example.historialmedico.data.AppDataBase
import com.example.historialmedico.data.ReglasMarcarToma
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

//boton "Marcar como tomada" de la notificacion, marca la toma sin abrir la app
class TomadaReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val alarmaId = intent.getLongExtra(EXTRA_ALARMA_ID, -1L)
        val hora = intent.getIntExtra(EXTRA_HORA, -1)
        val fecha = intent.getStringExtra(EXTRA_FECHA)
        if (alarmaId == -1L || hora == -1 || fecha == null) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                marcar(context, alarmaId, fecha, hora)
                //se quita despues de guardar, si algo falla la notificacion sigue ahi
                RecordatorioReceiver.quitarNotificacion(context, alarmaId)
            } finally {
                pendingResult.finish()
            }
        }
    }

    //el mismo marcarToma de Hoy, asi un segundo toque no descuenta otra vez
    private suspend fun marcar(context: Context, alarmaId: Long, fecha: String, hora: Int) {
        val database = AppDataBase.getInstance(context)
        val alarma = database.alarmaDao().getById(alarmaId)
        val medicamentoId = alarma?.medicamentoId ?: return
        val medicamento = database.medicamentoDao().getById(medicamentoId) ?: return
        if (!ReglasMarcarToma.sePuedeMarcar(alarma, medicamento, hora)) return
        database.controlTomaDao().marcarToma(medicamento.id, fecha, hora, true)
        database.tomasDelDiaDao().actualizar(medicamento.pacienteId, fecha)
    }

    companion object {
        private const val EXTRA_ALARMA_ID = "extra_alarma_id"
        private const val EXTRA_FECHA = "extra_fecha"
        private const val EXTRA_HORA = "extra_hora"

        //la fecha va en el boton y no se calcula al tocarlo, si se toca al otro dia marca la toma correcta
        fun accion(context: Context, alarmaId: Long, fecha: String, hora: Int): NotificationCompat.Action {
            val intent = Intent(context, TomadaReceiver::class.java).apply {
                putExtra(EXTRA_ALARMA_ID, alarmaId)
                putExtra(EXTRA_FECHA, fecha)
                putExtra(EXTRA_HORA, hora)
            }
            //uno por alarma, UPDATE_CURRENT deja la fecha de la ultima notificacion
            val pendiente = PendingIntent.getBroadcast(
                context, alarmaId.toInt(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            return NotificationCompat.Action.Builder(R.drawable.ic_medicamento, "Marcar como tomada", pendiente)
                //desde Android 12, en la pantalla de bloqueo pide desbloquear el telefono antes de marcar
                .setAuthenticationRequired(true)
                .setShowsUserInterface(false)
                .build()
        }
    }
}
