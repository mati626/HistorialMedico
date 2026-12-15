package com.example.historialmedico.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.historialmedico.util.OrdenAlfabetico
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Dao
interface MedicamentoDao {
    @Query("SELECT * FROM medicamentos WHERE pacienteId= :pacienteId")
    fun getByPacienteSinOrden(pacienteId: Long): Flow<List<Medicamento>>

    fun getByPaciente(pacienteId: Long): Flow<List<Medicamento>> =
        getByPacienteSinOrden(pacienteId).map { lista -> OrdenAlfabetico.ordenar(lista) { it.nombre } }

    @Query("SELECT * FROM medicamentos WHERE id= :id")
    suspend fun getById(id: Long): Medicamento?

    @Insert
    suspend fun insert(medicamento: Medicamento): Long

    @Update
    suspend fun update(medicamento: Medicamento)

    @Delete
    suspend fun delete(medicamento: Medicamento)

    //COALESCE: si no llevaba conteo(null) empieza a contar desde lo que se repone
    @Query("UPDATE medicamentos SET cantidad = COALESCE(cantidad, 0) + :pastillas WHERE id = :id")
    suspend fun reponer(id: Long, pastillas: Int)

    @Query("UPDATE medicamentos SET suspendidoDesde = :fecha WHERE id = :id")
    suspend fun cambiarSuspendido(id: Long, fecha: String?)

    @Query("UPDATE alarmas SET activo = :activo WHERE medicamentoId = :medicamentoId")
    suspend fun cambiarAlarmasActivas(medicamentoId: Long, activo: Boolean)

    @Query("SELECT * FROM alarmas WHERE medicamentoId = :medicamentoId")
    suspend fun getAlarmas(medicamentoId: Long): List<Alarma>

    //las alarmas inactivas no suenan ni se vuelven a programar al reiniciar el telefono
    @Transaction
    suspend fun suspender(id: Long, fecha: String) {
        cambiarSuspendido(id, fecha)
        cambiarAlarmasActivas(id, false)
    }

    //devuelve las alarmas ya activas para volver a programarlas
    @Transaction
    suspend fun reanudar(id: Long): List<Alarma> {
        cambiarSuspendido(id, null)
        cambiarAlarmasActivas(id, true)
        return getAlarmas(id)
    }

    @Insert
    suspend fun insertAlarma(alarma: Alarma): Long

    @Delete
    suspend fun deleteAlarmas(alarmas: List<Alarma>)

    @Transaction
    suspend fun insertConAlarmas(medicamento: Medicamento, horas: List<Int>):
            List<Alarma> {
        val medicamentoId = insert(medicamento)
        return horas.map { hora ->
            val alarma = Alarma(medicamentoId = medicamentoId, hora = hora)
            alarma.copy(id = insertAlarma(alarma))
        }
    }

    //cambia el medicamento y sus horas por diferencia, las que siguen no se tocan
    @Transaction
    suspend fun updateConAlarmas(
        medicamento: Medicamento,
        quitadas: List<Alarma>,
        nuevas: List<Int>
    ): List<Alarma> {
        //el formulario no sabe si esta suspendido, se mantiene lo que dice la base
        val suspendidoDesde = getById(medicamento.id)?.suspendidoDesde
        update(medicamento.copy(suspendidoDesde = suspendidoDesde))
        deleteAlarmas(quitadas)
        return nuevas.map { hora ->
            //una hora agregada a un suspendido tampoco suena hasta reanudarlo
            val alarma = Alarma(medicamentoId = medicamento.id, hora = hora, activo = suspendidoDesde == null)
            alarma.copy(id = insertAlarma(alarma))
        }
    }
}