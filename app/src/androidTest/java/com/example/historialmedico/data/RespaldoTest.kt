package com.example.historialmedico.data

import android.net.Uri
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.SecureRandom

private const val CONTRASENA = "clave de prueba"

//bases en archivos y no en memoria: el respaldo copia archivos cifrados igual que en el telefono
//todo queda en una carpeta propia del cache, no toca la base ni los documentos de la app
@RunWith(AndroidJUnit4::class)
class RespaldoTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val carpeta = File(context.cacheDir, "prueba_respaldo")
    private val documentosOrigen = File(carpeta, "documentos_origen")
    private val documentosDestino = File(carpeta, "documentos_destino")
    private val archivo = File(carpeta, "respaldo.db")
    private lateinit var origen: AppDataBase
    private lateinit var destino: AppDataBase

    //cada base con su propia clave al azar, como dos telefonos distintos
    private fun base(nombre: String): AppDataBase =
        Room.databaseBuilder(context, AppDataBase::class.java, File(carpeta, nombre).absolutePath)
            .openHelperFactory(SupportOpenHelperFactory(ByteArray(32).also { SecureRandom().nextBytes(it) }))
            .build()

    @Before
    fun crearBases() {
        System.loadLibrary("sqlcipher")
        carpeta.deleteRecursively()
        documentosOrigen.mkdirs()
        origen = base("origen.db")
        destino = base("destino.db")
    }

    @After
    fun borrarTodo() {
        origen.close()
        destino.close()
        carpeta.deleteRecursively()
    }

    //un paciente con una receta escaneada de mas de 1 MB, asi se guarda en varios trozos
    private suspend fun llenarOrigen(): ByteArray {
        val perfilId = origen.perfilDao().insert(Perfil(nombre = "Juan Lopez"))
        val pacienteId = origen.pacienteDao().insert(Paciente(perfilId = perfilId, nombre = "Juan Lopez", relacion = "Yo"))
        val foto = ByteArray(1_300_000).also { SecureRandom().nextBytes(it) }
        File(documentosOrigen, "receta.jpg").writeBytes(foto)
        origen.medicamentoDao().insertConAlarmas(
            Medicamento(
                pacienteId = pacienteId,
                nombre = "Enalapril",
                dosis = "10 mg",
                documentoUri = Uri.fromFile(File(documentosOrigen, "receta.jpg")).toString()
            ),
            listOf(480)
        )
        origen.vacunaDao().insertConRecordatorio(
            Vacuna(pacienteId = pacienteId, nombre = "Influenza", dosis = DosisVacuna.ANUAL, fecha = "2026-04-10", proximaDosis = "2027-04-10"),
            ReglasVacuna.recordatorio("2027-04-10", 1)
        )
        return foto
    }

    //lo que tenia el otro telefono no queda mezclado con lo restaurado
    private suspend fun llenarDestino() {
        val perfilId = destino.perfilDao().insert(Perfil(nombre = "Ana Perez"))
        val pacienteId = destino.pacienteDao().insert(Paciente(perfilId = perfilId, nombre = "Ana Perez", relacion = "Yo"))
        destino.medicamentoDao().insertConAlarmas(
            Medicamento(pacienteId = pacienteId, nombre = "Metformina", dosis = "850 mg"),
            listOf(600, 1200)
        )
    }

    @Test
    fun restaurar_dejaLosDatosYDocumentosDelRespaldo() {
        runBlocking {
            val foto = llenarOrigen()
            llenarDestino()

            Respaldo.crear(context, origen, documentosOrigen, archivo, CONTRASENA)
            val restaurados = Respaldo.restaurar(context, destino, archivo, CONTRASENA, documentosDestino)

            assertTrue(restaurados)
            val perfil = destino.perfilDao().getPerfil().first()!!
            assertEquals("Juan Lopez", perfil.nombre)
            val pacientes = destino.pacienteDao().getByPerfil(perfil.id).first()
            assertEquals(listOf("Juan Lopez"), pacientes.map { it.nombre })
            val medicamentos = destino.medicamentoDao().getByPaciente(pacientes.single().id).first()
            assertEquals(listOf("Enalapril"), medicamentos.map { it.nombre })
            //la ruta apunta a la carpeta de este telefono y la foto llego entera
            val receta = File(documentosDestino, "receta.jpg")
            assertEquals(Uri.fromFile(receta).toString(), medicamentos.single().documentoUri)
            assertArrayEquals(foto, receta.readBytes())
            //el recordatorio del medicamento y el de la vacuna, ninguno de la Metformina
            assertEquals(2, destino.alarmaDao().getTodosLosIds().size)
        }
    }

    //con otra contraseña no se abre, con la correcta si
    @Test
    fun revisar_otraContrasena_noAbreElRespaldo() {
        runBlocking {
            llenarOrigen()
            Respaldo.crear(context, origen, documentosOrigen, archivo, CONTRASENA)
            val version = destino.openHelper.readableDatabase.version

            assertEquals(ErrorRespaldo.CONTRASENA, Respaldo.revisar(archivo, "otra contraseña", version))
            assertEquals(null, Respaldo.revisar(archivo, CONTRASENA, version))
        }
    }
}
