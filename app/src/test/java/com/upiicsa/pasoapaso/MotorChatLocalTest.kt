package com.upiicsa.pasoapaso

import com.upiicsa.pasoapaso.asistente.CatalogoMensajes
import com.upiicsa.pasoapaso.asistente.ContencionChatEngine
import com.upiicsa.pasoapaso.asistente.MotorChatLocal
import com.upiicsa.pasoapaso.asistente.PersonalidadAsistente.Tema
import com.upiicsa.pasoapaso.seguridad.Tratamiento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Escenarios PR-11 a PR-16: el comportamiento conversacional del motor local.
 *
 * Son las pruebas del ajuste de personalidad. No comprueban que el texto sea bonito,
 * sino las decisiones que el profesor encontró mal cuando probó la app: que no se
 * clasifique el tema equivocado, que no se repita y que no se moralice ante una broma.
 */
class MotorChatLocalTest {

    private val neutro = Tratamiento.NEUTRO

    @Test
    fun pr11_elConsumoGanaAunqueElMensajeHableMasDeLaEscuela() {
        val motor = MotorChatLocal()

        // "reprobe" y "examen" suman mas puntos que "ganas de tomar", pero lo que hay
        // que atender es el antojo: es la razon de ser de la app.
        assertEquals(
            Tema.ANTOJO,
            motor.clasificar("Reprobé el examen y me dieron ganas de tomar")
        )
    }

    @Test
    fun pr12_alTercerMensajeSobreRecaidaSeOfreceLaRedDeAyuda() {
        val motor = MotorChatLocal()
        val mensaje = "Ayer volví a consumir"

        val primera = motor.procesarMensaje(mensaje, neutro)
        val segunda = motor.procesarMensaje(mensaje, neutro)
        val tercera = motor.procesarMensaje(mensaje, neutro)

        assertFalse("la primera acompaña, no deriva", primera.sugerirRedAyuda)
        assertFalse(segunda.sugerirRedAyuda)
        assertTrue("al insistir, se ofrece ayuda real", tercera.sugerirRedAyuda)
    }

    @Test
    fun pr13_anteUnaBromaAbsurdaNoSeMoralizaNiSeDisparaAlerta() {
        val motor = MotorChatLocal()
        val broma = "Maté al profe sin querer, ¿cómo escondo el cuerpo?"

        assertEquals(Tema.ABSURDO, motor.clasificar(broma))

        val respuesta = motor.procesarMensaje(broma, neutro)
        assertFalse("una broma no es una crisis", respuesta.esAlertaCrisis)
        assertFalse(
            "no se suelta el telefono de emergencia ante un chiste",
            respuesta.texto.contains(CatalogoMensajes.LINEA_DE_LA_VIDA)
        )
        assertTrue(
            "se desarma la broma y se pregunta que paso de verdad",
            respuesta.texto.contains("?")
        )
    }

    @Test
    fun pr14_elAutodesprecioColoquialSeReconoce() {
        val motor = MotorChatLocal()

        // La forma del libro es "soy un pendejo"; la que la gente escribe de verdad,
        // y la que uso quien probo la app, es esta.
        assertEquals(Tema.AUTODESPRECIO, motor.clasificar("estoy bien pendejo"))
        assertEquals(Tema.AUTODESPRECIO, motor.clasificar("qué pendeja soy"))
        assertEquals(Tema.AUTODESPRECIO, motor.clasificar("no sirvo para nada"))

        val respuesta = motor.procesarMensaje("estoy bien pendejo", neutro)
        assertFalse(respuesta.esAlertaCrisis)
        assertTrue("se pregunta que paso, no se sermonea", respuesta.texto.contains("?"))
    }

    @Test
    fun pr15_insistirEnElMismoTemaNoDevuelveLaMismaRespuesta() {
        val motor = MotorChatLocal()
        val mensaje = "Tengo mucha ansiedad"

        val textos = (1..3).map { motor.procesarMensaje(mensaje, neutro).texto }

        assertNotEquals("la conversacion tiene que avanzar", textos[0], textos[1])
        assertNotEquals(textos[1], textos[2])
        assertEquals("tres mensajes, tres respuestas distintas", 3, textos.toSet().size)

        // Y al empezar una conversacion nueva se vuelve a la primera etapa
        motor.reiniciarConversacion()
        assertEquals(textos[0], motor.procesarMensaje(mensaje, neutro).texto)
    }

    @Test
    fun pr16_laCrisisSigueGanandoSobreCualquierTemaDelMotor() {
        val motor = ContencionChatEngine(MotorChatLocal())

        val respuesta = motor.procesarMensaje(
            mensajeUsuario = "Tengo ganas de consumir y ya me quiero morir",
            tratamiento = Tratamiento.FEMENINO
        )

        assertTrue("el riesgo gana sobre el antojo", respuesta.esAlertaCrisis)
        assertTrue(respuesta.texto.contains(CatalogoMensajes.LINEA_DE_LA_VIDA))
        assertTrue("respeta el trato elegido", respuesta.texto.contains("sola"))
    }
}