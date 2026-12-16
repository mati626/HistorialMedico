package com.example.historialmedico.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VacunaDao {
    @Query("SELECT * FROM vacunas WHERE pacienteId = :pacienteId ORDER BY fecha ASC, id ASC")
    fun getByPaciente(pacienteId: Long): Flow<List<Vacuna>>

    @Query("SELECT * FROM vacunas WHERE id = :id")
    suspend fun getById(id: Long): Vacuna?

    @Insert
    suspend fun insert(vacuna: Vacuna): Long

    @Update
    suspend fun update(vacuna: Vacuna)

    @Delete
    suspend fun delete(vacuna: Vacuna)

    @Insert
    suspend fun insertAlarma(alarma: Alarma): Long

    @Delete
    suspend fun deleteAlarma(alarma: Alarma)

    //igual que en las horas medicas: la vacuna y su aviso se guardan juntos o ninguno
    @Transaction
    suspend fun insertConRecordatorio(vacuna: Vacuna, recordatorioMillis: Long?): Alarma? {
        val vacunaId = insert(vacuna)
        if (recordatorioMillis == null) return null
        val alarma = Alarma(vacunaId = vacunaId, fechaHoraMillis = recordatorioMillis)
        return alarma.copy(id = insertAlarma(alarma))
    }

    //borra el aviso anterior y crea el nuevo si hay uno
    @Transaction
    suspend fun updateConRecordatorio(vacuna: Vacuna, anterior: Alarma?, recordatorioMillis: Long?): Alarma? {
        update(vacuna)
        if (anterior != null) deleteAlarma(anterior)
        if (recordatorioMillis == null) return null
        val alarma = Alarma(vacunaId = vacuna.id, fechaHoraMillis = recordatorioMillis)
        return alarma.copy(id = insertAlarma(alarma))
    }
}
