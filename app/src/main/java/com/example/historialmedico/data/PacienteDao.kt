package com.example.historialmedico.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import androidx.room.Update
import com.example.historialmedico.util.OrdenAlfabetico
import kotlinx.coroutines.flow.map

@Dao
interface PacienteDao {
    @Query("SELECT * FROM pacientes WHERE perfilId = :perfilId")
    fun getByPerfilSinOrden(perfilId: Long): Flow<List<Paciente>>

    fun getByPerfil(perfilId: Long): Flow<List<Paciente>> =
        getByPerfilSinOrden(perfilId).map { lista -> OrdenAlfabetico.ordenar(lista) { it.nombre } }

    @Query("SELECT * FROM pacientes WHERE id = :id")
    suspend fun getById(id: Long): Paciente?

    @Query(
        """SELECT documentoUri FROM medicamentos WHERE pacienteId = :pacienteId AND documentoUri IS NOT NULL
        UNION ALL
        SELECT documentoUri FROM examenes WHERE pacienteId = :pacienteId AND documentoUri IS NOT NULL
    """
    )
    suspend fun getDocumentos(pacienteId: Long): List<String>

    //los de todos los pacientes, para borrar los archivos que ya no son de ningun registro
    @Query(
        """SELECT documentoUri FROM medicamentos WHERE documentoUri IS NOT NULL
        UNION ALL
        SELECT documentoUri FROM examenes WHERE documentoUri IS NOT NULL
    """
    )
    suspend fun getDocumentosEnUso(): List<String>

    @Insert
    suspend fun insert(paciente: Paciente): Long

    @Update
    suspend fun update(paciente: Paciente)

    @Delete
    suspend fun delete(paciente: Paciente)

    //la pantalla de emergencia solo lee esto: los pacientes que el dueño activo, cada uno con sus medicamentos
    @Transaction
    @Query("SELECT * FROM pacientes WHERE mostrarEmergencia = 1")
    fun getParaEmergenciaSinOrden(): Flow<List<PacienteEmergencia>>

    //el dueño del telefono primero y despues el resto por nombre, sortedBy no desordena los empates
    fun getParaEmergencia(): Flow<List<PacienteEmergencia>> =
        getParaEmergenciaSinOrden().map { lista ->
            OrdenAlfabetico.ordenar(lista) { it.paciente.nombre }
                .sortedByDescending { it.paciente.relacion == ReglasPaciente.YO }
        }

    //el bloqueo muestra la tarjeta de emergencia solo si hay algun paciente activado
    @Query("SELECT EXISTS(SELECT 1 FROM pacientes WHERE mostrarEmergencia = 1)")
    fun hayEmergencia(): Flow<Boolean>

    //cambia solo esta columna, asi el interruptor no pisa los otros datos del paciente
    @Query("UPDATE pacientes SET mostrarEmergencia = :mostrar WHERE id = :id")
    suspend fun setMostrarEmergencia(id: Long, mostrar: Boolean)
}