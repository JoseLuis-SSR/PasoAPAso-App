package com.upiicsa.pasoapaso

import com.upiicsa.pasoapaso.diario.DetonanteEntity
import com.upiicsa.pasoapaso.diario.FranjaHoraria
import com.upiicsa.pasoapaso.diario.NotaConDetonante
import com.upiicsa.pasoapaso.diario.NotaDao
import com.upiicsa.pasoapaso.diario.NotaEmocionalEntity
import com.upiicsa.pasoapaso.diario.PatronesAnalyzer
import com.upiicsa.pasoapaso.seguridad.Tratamiento
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Umbral acordado con el equipo: hacen falta UMBRAL_MINIMO_REGISTROS registros con
 * malestar >= 4 en la MISMA franja horaria para sugerir un patrón.
 *
 * Las franjas son madrugada 0-5, mañana 6-11, tarde 12-18 y noche 19-23.
 */
class PatronesAnalyzerTest {

    private class FakeNotaDao(private val fechasAltas: List<Long>) : NotaDao {
        override suspend fun insertar(nota: NotaEmocionalEntity): Long = 1L
        override fun observarTodas(): Flow<List<NotaConDetonante>> = emptyFlow()
        override fun observarDetonantes(): Flow<List<DetonanteEntity>> = emptyFlow()
        override suspend fun insertarDetonantes(detonantes: List<DetonanteEntity>) {}
        override suspend fun obtenerFechasMalestarAlto(desde: Long, nivel: Int): List<Long> = fechasAltas
        override suspend fun contarAltasDesde(desde: Long, nivel: Int): Int = fechasAltas.size
    }

    private val zona: ZoneId = ZoneId.systemDefault()

    private fun enMillis(dia: Int, hora: Int, minuto: Int = 0): Long =
        LocalDateTime.of(2026, 11, dia, hora, minuto).atZone(zona).toInstant().toEpochMilli()

    @Test
    fun detectaPatronNocturnoConTresRegistrosAltosEnLaNoche() = runBlocking {
        val noches = listOf(
            enMillis(dia = 23, hora = 22, minuto = 15),
            enMillis(dia = 24, hora = 21, minuto = 40),
            enMillis(dia = 25, hora = 23, minuto = 5)
        )
        val ahora = enMillis(dia = 25, hora = 23, minuto = 30)

        val resultado = PatronesAnalyzer(FakeNotaDao(noches))
            .analizarUltimosSieteDias(Tratamiento.FEMENINO, ahora)

        assertNotNull(resultado)
        assertEquals(FranjaHoraria.NOCHE, resultado!!.franja)
        assertEquals(3, resultado.totalRegistrosAltos)
        assertTrue(resultado.mensajePreventivo.contains("acompañada"))
    }

    @Test
    fun noDisparaPatronConDosRegistrosEnLaMismaFranja() = runBlocking {
        val dos = listOf(
            enMillis(dia = 24, hora = 22),
            enMillis(dia = 25, hora = 21)
        )
        val ahora = enMillis(dia = 25, hora = 23)

        val resultado = PatronesAnalyzer(FakeNotaDao(dos))
            .analizarUltimosSieteDias(Tratamiento.NEUTRO, ahora)

        assertNull(resultado)
    }

    @Test
    fun noDisparaPatronConUnSoloRegistroAlto() = runBlocking {
        val ahora = System.currentTimeMillis()
        val analyzer = PatronesAnalyzer(FakeNotaDao(listOf(ahora - 3_600_000L)))

        val resultado = analyzer.analizarUltimosSieteDias(Tratamiento.NEUTRO, ahora)
        assertNull(resultado)
    }

    @Test
    fun noDisparaPatronCuandoLosTresCaenEnFranjasDistintas() = runBlocking {
        val dispersos = listOf(
            enMillis(dia = 23, hora = 3),
            enMillis(dia = 24, hora = 9),
            enMillis(dia = 25, hora = 15)
        )
        val ahora = enMillis(dia = 25, hora = 23)

        val resultado = PatronesAnalyzer(FakeNotaDao(dispersos))
            .analizarUltimosSieteDias(Tratamiento.NEUTRO, ahora)

        assertNull(resultado)
    }

    @Test
    fun elTratoElegidoCambiaLaConcordanciaDelMensaje() = runBlocking {
        val noches = listOf(
            enMillis(dia = 23, hora = 22),
            enMillis(dia = 24, hora = 21),
            enMillis(dia = 25, hora = 23)
        )
        val ahora = enMillis(dia = 25, hora = 23, minuto = 30)

        val enMasculino = PatronesAnalyzer(FakeNotaDao(noches))
            .analizarUltimosSieteDias(Tratamiento.MASCULINO, ahora)
        val enNeutro = PatronesAnalyzer(FakeNotaDao(noches))
            .analizarUltimosSieteDias(Tratamiento.NEUTRO, ahora)

        assertNotNull(enMasculino)
        assertTrue(enMasculino!!.mensajePreventivo.contains("acompañado"))
        assertNotNull(enNeutro)
        assertTrue(enNeutro!!.mensajePreventivo.contains("con compañía"))
    }
}