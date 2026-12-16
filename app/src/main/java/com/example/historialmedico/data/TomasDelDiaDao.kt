package com.example.historialmedico.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TomasDelDiaDao {
    //las mismas que muestra Hoy: cada recordatorio con hora de un medicamento que no esta suspendido
    @Query(
        """SELECT COUNT(*) FROM alarmas
        INNER JOIN medicamentos ON alarmas.medicamentoId = medicamentos.id
        WHERE medicamentos.pacienteId = :pacienteId AND medicamentos.suspendidoDesde IS NULL
            AND alarmas.hora IS NOT NULL"""
    )
    suspend fun contarEsperadas(pacienteId: Long): Int

    //solo las marcadas de un recordatorio que sigue existiendo, igual que en Hoy
    @Query(
        """SELECT COUNT(*) FROM controles_toma
        INNER JOIN medicamentos ON controles_toma.medicamentoId = medicamentos.id
        WHERE medicamentos.pacienteId = :pacienteId AND medicamentos.suspendidoDesde IS NULL
            AND controles_toma.fecha = :fecha AND controles_toma.tomado = 1
            AND EXISTS (SELECT 1 FROM alarmas WHERE alarmas.medicamentoId = controles_toma.medicamentoId
                AND alarmas.hora = controles_toma.hora)"""
    )
    suspend fun contarTomadas(pacienteId: Long, fecha: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(dia: TomasDelDia)

    @Query("DELETE FROM tomas_del_dia WHERE pacienteId = :pacienteId AND fecha = :fecha")
    suspend fun borrarDia(pacienteId: Long, fecha: String)

    @Query("SELECT * FROM tomas_del_dia WHERE pacienteId = :pacienteId AND fecha BETWEEN :desde AND :hasta")
    fun getEntre(pacienteId: Long, desde: String, hasta: String): Flow<List<TomasDelDia>>

    @Query("SELECT id FROM pacientes")
    suspend fun getIdsPacientes(): List<Long>

    //solo se llama con el dia de hoy (o ayer para una alarma atrasada), asi los dias pasados no cambian
    //sin tomas ese dia no queda fila, el calendario lo muestra sin datos
    @Transaction
    suspend fun actualizar(pacienteId: Long, fecha: String) {
        val esperadas = contarEsperadas(pacienteId)
        if (esperadas == 0) {
            borrarDia(pacienteId, fecha)
            return
        }
        guardar(TomasDelDia(pacienteId, fecha, esperadas, contarTomadas(pacienteId, fecha)))
    }

    //al abrir la app, asi queda el dia aunque no se abra cada paciente
    @Transaction
    suspend fun actualizarTodos(fecha: String) {
        getIdsPacientes().forEach { actualizar(it, fecha) }
    }
}
