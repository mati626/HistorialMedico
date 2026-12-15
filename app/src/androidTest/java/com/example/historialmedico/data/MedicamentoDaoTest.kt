package com.example.historialmedico.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MedicamentoDaoTest {
    private lateinit var db: AppDataBase
    private var pacienteId=0L

    @Before
    fun crearBaseConPaciente(){
        val context= InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AppDataBase::class.java).build()
        runBlocking {
            val perfilId = db.perfilDao().insert(Perfil(nombre = "Juan Lopez"))
            pacienteId = db.pacienteDao().insert(Paciente(perfilId = perfilId, nombre = "Juan Lopez", relacion = "Yo"))
        }
    }

    @After
    fun cerrarBase(){
        db.close()
    }

    @Test
    fun insertConAlarmas_dosHoras_guardaDosAlarmas(){
        runBlocking {
            val medicamento= Medicamento(pacienteId=pacienteId, nombre = "Enalapril Maleato", dosis = "10 mg")
            val alarmas=db.medicamentoDao().insertConAlarmas(medicamento, listOf(480,1200))

            assertEquals(2, alarmas.size)
            assertTrue(alarmas.all { it.id>0 && it.activo })
            val guardadas = db.alarmaDao().getDeMedicamentos(pacienteId).first()
            assertEquals(listOf(480,1200), guardadas.map{it.hora})
        }
    }

    @Test
    fun insertConAlarmas_sinHoras_guardaSoloMedicamento(){
        runBlocking {
            val medicamento= Medicamento(pacienteId=pacienteId, nombre = "Enalapril Maleato", dosis = "10 mg")
            val alarmas=db.medicamentoDao().insertConAlarmas(medicamento, emptyList())

            assertEquals(0, alarmas.size)
            assertEquals(1, db.medicamentoDao().getByPaciente(pacienteId).first().size)
        }
    }

    //si al reanudar no se activan, el paciente deja de recibir el recordatorio sin darse cuenta
    @Test
    fun suspenderYReanudar_apagaYPrendeSusAlarmas(){
        runBlocking {
            val dao = db.medicamentoDao()
            val medicamento= Medicamento(pacienteId=pacienteId, nombre = "Enalapril Maleato", dosis = "10 mg")
            val id = dao.insertConAlarmas(medicamento, listOf(480,1200)).first().medicamentoId!!

            dao.suspender(id, "2026-12-15")
            assertEquals("2026-12-15", dao.getById(id)?.suspendidoDesde)
            //getActivas es lo que se vuelve a programar al reiniciar el telefono
            assertTrue(db.alarmaDao().getActivas().isEmpty())

            val reanudadas = dao.reanudar(id)
            assertEquals(null, dao.getById(id)?.suspendidoDesde)
            assertEquals(listOf(480,1200), reanudadas.mapNotNull { it.hora }.sorted())
            assertTrue(reanudadas.all { it.activo })
            assertEquals(2, db.alarmaDao().getActivas().size)
        }
    }

    //el formulario arma el medicamento sin la fecha de suspension, editarlo no lo tiene que reanudar
    @Test
    fun editarSuspendido_sigueSuspendidoYLaHoraNuevaNoSuena(){
        runBlocking {
            val dao = db.medicamentoDao()
            val medicamento= Medicamento(pacienteId=pacienteId, nombre = "Enalapril Maleato", dosis = "10 mg")
            val id = dao.insertConAlarmas(medicamento, listOf(480)).first().medicamentoId!!
            dao.suspender(id, "2026-12-15")

            val editado = Medicamento(id = id, pacienteId = pacienteId, nombre = "Enalapril Maleato", dosis = "20 mg")
            val nuevas = dao.updateConAlarmas(editado, quitadas = emptyList(), nuevas = listOf(1200))

            assertEquals("2026-12-15", dao.getById(id)?.suspendidoDesde)
            assertEquals("20 mg", dao.getById(id)?.dosis)
            assertTrue(nuevas.none { it.activo })
            assertTrue(db.alarmaDao().getActivas().isEmpty())
        }
    }
}