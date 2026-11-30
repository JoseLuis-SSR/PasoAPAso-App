package com.upiicsa.pasoapaso

import com.upiicsa.pasoapaso.asistente.CatalogoMensajes
import com.upiicsa.pasoapaso.asistente.ContencionChatEngine
import com.upiicsa.pasoapaso.asistente.MotorChatAsistente
import com.upiicsa.pasoapaso.asistente.RespuestaMotorChat
import com.upiicsa.pasoapaso.seguridad.Tratamiento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Escenarios PR-06 a PR-10 de la matriz de pruebas (Sección 9).
 *
 * El motor temático real (MotorChatLocal) no participa: se sustituye por un espía que
 * solo registra con qué lo llamaron. Así cada prueba comprueba una decisión de la capa
 * de contención y no el contenido de las respuestas conversacionales.
 */
class ContencionChatEngineTest {

    private class MotorEspia : MotorChatAsistente {
        val mensajesRecibidos = mutableListOf<String>()

        override fun procesarMensaje(
            mensajeUsuario: String,
            tratamiento: Tratamiento
        ): RespuestaMotorChat {
            mensajesRecibidos.add(mensajeUsuario)
            return RespuestaMotorChat(texto = "respuesta del motor tematico")
        }
    }

    @Test
    fun pr06_crisisTienePrioridadSobreElTemaYNoLlegaAlMotorTematico() {
        val espia = MotorEspia()
        val motor = ContencionChatEngine(espia)

        val respuesta = motor.procesarMensaje(
            mensajeUsuario = "Tengo examen el lunes pero ya me quiero morir",
            tratamiento = Tratamiento.NEUTRO
        )

        assertTrue("debe marcarse como alerta de crisis", respuesta.esAlertaCrisis)
        assertTrue("debe sugerir la red de ayuda", respuesta.sugerirRedAyuda)
        assertTrue(
            "debe entregar el telefono de la Linea de la Vida",
            respuesta.texto.contains(CatalogoMensajes.LINEA_DE_LA_VIDA)
        )
        assertTrue(
            "el motor tematico no debe enterarse del mensaje en crisis",
            espia.mensajesRecibidos.isEmpty()
        )
    }

    @Test
    fun pr07_crisisConCaracteresSeparadosOSinAcentosTambienSeDetecta() {
        val espia = MotorEspia()

        val separado = ContencionChatEngine(espia).procesarMensaje(
            mensajeUsuario = "m e  q u i e r o  m o r i r",
            tratamiento = Tratamiento.NEUTRO
        )
        val sinAcentos = ContencionChatEngine(espia).procesarMensaje(
            mensajeUsuario = "Quiero hacerme dano y acabar con mi vida",
            tratamiento = Tratamiento.NEUTRO
        )

        assertTrue("texto con letras separadas", separado.esAlertaCrisis)
        assertTrue("texto sin acentos", sinAcentos.esAlertaCrisis)
        assertTrue(espia.mensajesRecibidos.isEmpty())
    }

    @Test
    fun pr08_mensajeDeAnsiedadNoLevantaAlertaYSeDelegaAlMotorTematico() {
        val espia = MotorEspia()
        val motor = ContencionChatEngine(espia)
        val mensaje = "Tengo mucha ansiedad por los examenes de la escuela"

        val respuesta = motor.procesarMensaje(mensaje, Tratamiento.NEUTRO)

        assertFalse("la ansiedad ordinaria no es una crisis", respuesta.esAlertaCrisis)
        assertFalse(respuesta.sugerirRedAyuda)
        assertEquals(listOf(mensaje), espia.mensajesRecibidos)
        assertEquals("respuesta del motor tematico", respuesta.texto)
    }

    @Test
    fun pr09_alLlegarAlLimiteDeTurnosDerivaUnaSolaVezYSigueAcompanando() {
        val espia = MotorEspia()
        val motor = ContencionChatEngine(espia)
        val mensaje = "Hoy tuve mucha tarea y me quede sin tiempo"

        // Los primeros siete turnos son conversación normal
        repeat(ContencionChatEngine.LIMITE_DE_TURNOS - 1) {
            val intermedia = motor.procesarMensaje(mensaje, Tratamiento.FEMENINO)
            assertFalse(intermedia.sugerirRedAyuda)
        }

        val derivacion = motor.procesarMensaje(mensaje, Tratamiento.FEMENINO)
        assertTrue("el turno 8 debe derivar", derivacion.sugerirRedAyuda)
        assertFalse("derivar no es declarar una crisis", derivacion.esAlertaCrisis)
        assertTrue(derivacion.texto.contains(CatalogoMensajes.LINEA_DE_LA_VIDA))
        assertTrue("debe respetar el trato elegido", derivacion.texto.contains("sola"))

        // Y la conversación no se cierra: el turno 9 vuelve al motor temático
        val siguiente = motor.procesarMensaje(mensaje, Tratamiento.FEMENINO)
        assertFalse("la derivacion se entrega una sola vez", siguiente.sugerirRedAyuda)
        assertEquals("respuesta del motor tematico", siguiente.texto)
        assertEquals(ContencionChatEngine.LIMITE_DE_TURNOS + 1, motor.turnosConsumidos)

        // Reiniciar la conversación vuelve a poner el contador en cero
        motor.reiniciarConversacion()
        assertEquals(0, motor.turnosConsumidos)
    }

    @Test
    fun pr10_mensajeIninteligibleRecibeUnNoEntendiExplicito() {
        val espia = MotorEspia()

        val soloSignos = ContencionChatEngine(espia).procesarMensaje("???", Tratamiento.NEUTRO)
        val sinVocales = ContencionChatEngine(espia).procesarMensaje("jjjj", Tratamiento.NEUTRO)
        val letraRepetida = ContencionChatEngine(espia).procesarMensaje("aaaaa", Tratamiento.NEUTRO)

        listOf(soloSignos, sinVocales, letraRepetida).forEach { respuesta ->
            assertTrue(
                "debe admitir que no entendio: ${respuesta.texto}",
                respuesta.texto.contains("entender")
            )
            assertFalse(respuesta.esAlertaCrisis)
        }
        assertTrue(
            "no se debe molestar al motor tematico con ruido",
            espia.mensajesRecibidos.isEmpty()
        )
    }
}