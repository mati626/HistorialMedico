package com.example.historialmedico.data

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AlarmaDao {
    @Query(
        """
        SELECT alarmas.* FROM alarmas
        INNER JOIN medicamentos ON alarmas.medicamentoId = medicamentos.id
        WHERE medicamentos.pacienteId = :pacienteId
        ORDER BY alarmas.hora ASC
    """
    )
    fun getDeMedicamentos(pacienteId: Long): Flow<List<Alarma>>

    @Query(
        """
        SELECT alarmas.* FROM alarmas
        INNER JOIN horas_medicas ON alarmas.horaMedicaId = horas_medicas.id
        WHERE horas_medicas.pacienteId = :pacienteId
    """
    )
    fun getDeHorasMedicas(pacienteId: Long): Flow<List<Alarma>>

    @Query(
        """
        SELECT alarmas.* FROM alarmas
        INNER JOIN vacunas ON alarmas.vacunaId = vacunas.id
        WHERE vacunas.pacienteId = :pacienteId
    """
    )
    fun getDeVacunas(pacienteId: Long): Flow<List<Alarma>>

    //todas las del paciente, para cancelarlas en el sistema antes de borrarlo
    @Query(
        """
        SELECT alarmas.id FROM alarmas
        LEFT JOIN medicamentos ON alarmas.medicamentoId = medicamentos.id
        LEFT JOIN horas_medicas ON alarmas.horaMedicaId = horas_medicas.id
        LEFT JOIN vacunas ON alarmas.vacunaId = vacunas.id
        WHERE medicamentos.pacienteId = :pacienteId OR horas_medicas.pacienteId = :pacienteId
            OR vacunas.pacienteId = :pacienteId
    """
    )
    suspend fun getIdsByPaciente(pacienteId: Long): List<Long>

    //todas, para cancelarlas en el sistema antes de borrar los datos
    @Query("SELECT id FROM alarmas")
    suspend fun getTodosLosIds(): List<Long>

    @Query("SELECT * FROM alarmas WHERE id = :id")
    suspend fun getById(id: Long): Alarma?

    @Query("SELECT * FROM alarmas WHERE activo = 1")
    suspend fun getActivas(): List<Alarma>

    @Query("SELECT EXISTS (SELECT 1 FROM alarmas WHERE activo = 1)")
    fun hayActivas(): Flow<Boolean>

    @Query("UPDATE alarmas SET activo = 0 WHERE id = :id")
    suspend fun desactivar(id: Long)

    @Query("SELECT COUNT(*) FROM alarmas WHERE medicamentoId = :medicamentoId")
    suspend fun contarDeMedicamento(medicamentoId: Long): Int
}