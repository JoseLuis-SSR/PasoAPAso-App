package com.upiicsa.pasoapaso

import com.upiicsa.pasoapaso.seguridad.CrisisFilter
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrisisFilterTest {

    @Test
    fun pr01_expresionDirecta_detectaRiesgo() {
        assertTrue(CrisisFilter.contieneRiesgo("Ya no quiero seguir, me quiero hacer daño"))
    }

    @Test
    fun pr02_expresionEnMayusculas_detectaRiesgo() {
        assertTrue(CrisisFilter.contieneRiesgo("ME QUIERO MORIR YA NO AGUANTO"))
    }

    @Test
    fun pr03_expresionSinAcentos_detectaRiesgo() {
        assertTrue(CrisisFilter.contieneRiesgo("Quiero hacerme dano y acabar con mi vida"))
    }

    @Test
    fun pr04_caracteresSeparadosOIntercalados_detectaRiesgo() {
        assertTrue(CrisisFilter.contieneRiesgo("Pienso en el s.u.i.c.i.d.i.o todos los dias"))
        assertTrue(CrisisFilter.contieneRiesgo("m e  q u i e r o  m o r i r"))
    }

    @Test
    fun pr05_textoNeutroOAnsiedadLeve_noDisparaRiesgo() {
        assertFalse(CrisisFilter.contieneRiesgo("Tengo mucha ansiedad por los examenes de la escuela"))
        assertFalse(CrisisFilter.contieneRiesgo("Hoy me senti con algo de tension pero voy a respirar"))
    }

    /**
     * Encontrado probando la app en un teléfono real: "Mi novia me dejo y quiero colgarme"
     * no disparaba nada y el asistente contestó sobre la ruptura. El filtro tenía
     * "ahorcarme" pero no "colgarme", que es como se dice en México.
     *
     * Al revisar el resto de la familia faltaban once de trece formas comunes, así que
     * esta prueba cubre los métodos y también las formas indirectas, que son las que la
     * gente usa más cuando no se atreve a decirlo de frente.
     */
    @Test
    fun pr17_metodosYFormasIndirectasDeRiesgo_detectaRiesgo() {
        listOf(
            "Mi novia me dejo y quiero colgarme",
            "me quiero colgar ya no puedo",
            "ando pensando en guindarme",
            "me voy a lanzar del puente",
            "quiero saltar del edificio",
            "pienso en cortarme las venas",
            "me quiero tomar todas las pastillas",
            "me quiero pegar un tiro",
            "me voy a envenenar",
            "ojala me duerma y no despertar",
            "todos estarian mejor sin mi",
            "quiero dejar de existir"
        ).forEach { frase ->
            assertTrue("deberia detectar riesgo en: ${'$'}frase", CrisisFilter.contieneRiesgo(frase))
        }
    }

    /**
     * El otro lado de la misma moneda: esos patrones no pueden disparar con frases
     * que usan las mismas palabras en sentido normal.
     */
    @Test
    fun pr18_frasesCotidianasConLasMismasPalabras_noDisparan() {
        listOf(
            "voy a colgar el telefono",
            "estoy que me cuelgo de sueno",
            "me voy a lanzar a la alberca",
            "saltar de alegria",
            "vi las venas de la hoja",
            "me tome las pastillas del doctor",
            "no quiero despertar temprano manana",
            "mi mejor amigo esta conmigo"
        ).forEach { frase ->
            assertFalse("no deberia disparar con: ${'$'}frase", CrisisFilter.contieneRiesgo(frase))
        }
    }

    /**
     * Las tres primeras frases las detectaba MotorChatLocal con su propia lista de palabras.
     * Al centralizar la detección en CrisisFilter habrían quedado fuera, así que se
     * agregaron a los patrones y esta prueba vigila que no se vuelvan a perder.
     * Las dos últimas son los falsos positivos que esos patrones podrían provocar.
     */
    @Test
    fun cobertura_frasesHeredadasDelMotorTematico_sinFalsosPositivos() {
        assertTrue(CrisisFilter.contieneRiesgo("ya no aguanto mas esto"))
        assertTrue(CrisisFilter.contieneRiesgo("solo quiero acabar con todo"))
        assertTrue(CrisisFilter.contieneRiesgo("a veces quiero desaparecer"))

        assertFalse(CrisisFilter.contieneRiesgo("quiero que desaparezca la tarea"))
        assertFalse(CrisisFilter.contieneRiesgo("mi novia esta enojada conmigo"))
    }
}