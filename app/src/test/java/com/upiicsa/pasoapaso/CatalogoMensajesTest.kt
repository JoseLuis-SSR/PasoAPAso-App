package com.upiicsa.pasoapaso

import com.upiicsa.pasoapaso.asistente.CatalogoMensajes
import com.upiicsa.pasoapaso.seguridad.Tratamiento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * El mensaje de crisis siempre respetó el trato elegido en el registro, pero el título
 * de la tarjeta que aparece encima estaba escrito fijo en AsistenteScreen: decía
 * "en soledad" aunque el mensaje de abajo dijera "solo" o "sola". Era el único lugar
 * donde la app se olvidaba de cómo pidieron que le hablaran, y justo en el momento
 * en que más importa.
 *
 * Al mover el título a CatalogoMensajes los dos salen de la misma función. Estas
 * pruebas vigilan que no se vuelvan a separar.
 */
class CatalogoMensajesTest {

    @Test
    fun pr22_tituloDelBannerDeCrisis_concuerdaConElTrato() {
        assertEquals(
            "No tienes que cargar esto solo",
            CatalogoMensajes.tituloBannerCrisis(Tratamiento.MASCULINO)
        )
        assertEquals(
            "No tienes que cargar esto sola",
            CatalogoMensajes.tituloBannerCrisis(Tratamiento.FEMENINO)
        )
        assertEquals(
            "No tienes que cargar esto en soledad",
            CatalogoMensajes.tituloBannerCrisis(Tratamiento.NEUTRO)
        )
    }

    @Test
    fun pr23_tarjetaYMensajeDeCrisis_usanLaMismaPalabra() {
        Tratamiento.entries.forEach { trato ->
            val palabra = CatalogoMensajes.tituloBannerCrisis(trato)
                .removePrefix("No tienes que cargar esto ")

            assertTrue(
                "la tarjeta dice '$palabra' pero el mensaje de crisis no, con el trato $trato",
                CatalogoMensajes.crisis(trato).texto.contains(palabra)
            )
        }
    }

    /**
     * El mensaje de crisis es el único que no puede fallar nunca: si se queda sin la
     * ruta de ayuda deja de servir para lo que existe.
     */
    @Test
    fun pr24_elMensajeDeCrisis_siempreEntregaLaRutaDeAyuda() {
        Tratamiento.entries.forEach { trato ->
            val respuesta = CatalogoMensajes.crisis(trato)

            assertTrue(
                "falta la Línea de la Vida con el trato $trato",
                respuesta.texto.contains(CatalogoMensajes.LINEA_DE_LA_VIDA)
            )
            assertTrue(
                "falta el ${CatalogoMensajes.EMERGENCIAS} con el trato $trato",
                respuesta.texto.contains(CatalogoMensajes.EMERGENCIAS)
            )
            assertTrue("debe marcarse como alerta de crisis", respuesta.esAlertaCrisis)
            assertTrue("debe sugerir la red de ayuda", respuesta.sugerirRedAyuda)
        }
    }
}