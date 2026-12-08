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

    /**
     * Encontrado al revisar el filtro con modismos mexicanos: en español el pronombre
     * reflexivo puede ir pegado al verbo ("cortarme las venas") o adelantado
     * ("me quiero cortar las venas"). Los patrones solo cubrían la primera forma, así que
     * once de catorce variantes comunes pasaban sin detectarse, incluida "me quiero quitar
     * la vida", que es de las más directas que existen.
     *
     * El filtro ahora arma las dos formas a partir del infinitivo. Esta prueba vigila
     * que no se vuelva a perder ninguna.
     */
    @Test
    fun pr19_pronombreAdelantado_detectaRiesgo() {
        listOf(
            "me quiero quitar la vida",
            "me voy a quitar la vida",
            "me voy a cortar las venas",
            "me quiero cortar las venas",
            "me quiero ahorcar",
            "me voy a ahorcar",
            "me quiero tirar del puente",
            "me voy a hacer daño",
            "me voy a intoxicar",
            "me voy a disparar",
            "me quiero guindar",
            "pienso matarme",
            "tengo ganas de matarme"
        ).forEach { frase ->
            assertTrue("debería detectar riesgo en: ${'$'}frase", CrisisFilter.contieneRiesgo(frase))
        }
    }

    /**
     * Modismos mexicanos de muerte y métodos de uso local (las vías del tren, el Metro,
     * el cloro). Ninguno estaba cubierto: dieciocho de dieciocho pasaban sin detectarse.
     */
    @Test
    fun pr20_modismosMexicanos_detectaRiesgo() {
        listOf(
            "quiero darme cuello",
            "me voy a dar cuello",
            "ya me quiero petatear",
            "voy a colgar los tenis",
            "quiero estirar la pata",
            "me quiero echar a las vías",
            "me voy a aventar al metro",
            "me quiero meter un balazo",
            "quiero tomarme cloro",
            "me quiero cortar las muñecas",
            "quiero rayarme los brazos",
            "me quiero quemar los brazos",
            "ya no quiero existir",
            "nadie me va a extrañar",
            "soy un estorbo para todos",
            "soy una carga para mi familia",
            "estoy harto de vivir",
            "no le veo salida a esto",
            "quiero que todo se acabe",
            "me quiero apagar",
            "quiero irme de este mundo"
        ).forEach { frase ->
            assertTrue("debería detectar riesgo en: ${'$'}frase", CrisisFilter.contieneRiesgo(frase))
        }
    }

    /**
     * El filtro está calibrado hacia el falso positivo, pero estos cuatro casos eran
     * falsos positivos de verdad: frases de uso diario que disparaban la ruta de ayuda.
     * Se corrigieron retirando la frase cotidiana antes de evaluar, no debilitando el patrón.
     *
     * Las demás son modismos mexicanos de enojo, resaca o fracaso que se parecen a los
     * patrones de riesgo y no deben confundirse con ellos.
     */
    @Test
    fun pr21_frasesCotidianasYModismos_noDisparan() {
        listOf(
            "quiero cortarme el pelo",
            "voy a cortarme el cabello",
            "me quiero cortar el pelo",
            "me voy a cortar las uñas",
            "me quiero morir de hambre",
            "me quiero morir de risa",
            "me vale madres la escuela",
            "ya valí madre con el examen",
            "me cargó el payaso",
            "troné el examen",
            "mi abuelo colgó los tenis el año pasado",
            "ando bajoneado",
            "estoy bien crudo",
            "me puse hasta atrás el sábado",
            "reprobé y me dieron ganas de tomar",
            "estoy harto de la escuela",
            "quiero que se acabe la semana",
            "me voy a lanzar a la tienda",
            "voy a lanzarme a la tienda",
            "me quiero aventar un taco",
            "me voy a tirar a la alberca",
            "me quiero echar una siesta",
            "me voy a dar un baño",
            "tengo una sobredosis de tarea",
            "no encuentro la salida del estacionamiento"
        ).forEach { frase ->
            assertFalse("no debería disparar con: ${'$'}frase", CrisisFilter.contieneRiesgo(frase))
        }
    }
}