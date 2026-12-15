package com.example.historialmedico.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import androidx.room.Transaction

@Dao
interface ControlTomaDao {
    @Query(
        """ SELECT controles_toma.* FROM controles_toma
    INNER JOIN medicamentos ON controles_toma.medicamentoId=medicamentos.id
    WHERE medicamentos.pacienteId=:pacienteId AND controles_toma.fecha=:fecha """
    )
    fun getDelDia(pacienteId: Long, fecha: String): Flow<List<ControlToma>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(controlToma: ControlToma)

    @Query("SELECT tomado FROM controles_toma WHERE medicamentoId = :medicamentoId AND fecha = :fecha AND hora = :hora")
    suspend fun estaTomada(medicamentoId: Long, fecha: String, hora: Int): Boolean?

    @Query("SELECT * FROM controles_toma WHERE medicamentoId = :medicamentoId AND fecha = :fecha AND hora = :hora")
    suspend fun getToma(medicamentoId: Long, fecha: String, hora: Int): ControlToma?

    @Query("SELECT * FROM medicamentos WHERE id = :medicamentoId")
    suspend fun getMedicamento(medicamentoId: Long): Medicamento?

    @Query("UPDATE medicamentos SET cantidad = cantidad + :cambio WHERE id = :medicamentoId AND cantidad IS NOT NULL")
    suspend fun sumarPastillas(medicamentoId: Long, cambio: Int)

    //solo mueve la cantidad si la toma cambia de estado, asi un doble toque no descuenta 2 veces
    @Transaction
    suspend fun marcarToma(medicamentoId: Long, fecha: String, hora: Int, tomado: Boolean) {
        val anterior = getToma(medicamentoId, fecha, hora)
        if ((anterior?.tomado ?: false) == tomado) return
        val medicamento = getMedicamento(medicamentoId) ?: return
        if (tomado) {
            val descontadas = ReglasPastillas.aDescontar(medicamento.cantidad, medicamento.unidadesPorToma)
            guardar(ControlToma(medicamentoId = medicamentoId, fecha = fecha, hora = hora, tomado = true, descontadas = descontadas))
            sumarPastillas(medicamentoId, -descontadas)
        } else {
            guardar(ControlToma(medicamentoId = medicamentoId, fecha = fecha, hora = hora, tomado = false))
            sumarPastillas(medicamentoId, ReglasPastillas.aDevolver(anterior?.descontadas, medicamento.unidadesPorToma))
        }
    }
}