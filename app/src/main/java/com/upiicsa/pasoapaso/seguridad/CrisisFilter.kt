package com.upiicsa.pasoapaso.seguridad

import java.text.Normalizer

object CrisisFilter {

    /**
     * Evalúa si el texto contiene indicadores de riesgo de suicidio o autolesión.
     * Calibrado hacia el falso positivo: prioriza mostrar la ruta de ayuda (Línea de la Vida,
     * 911 y contacto de confianza) antes que omitir una señal real (HU-07, Sección 6).
     */
    fun contieneRiesgo(texto: String): Boolean {
        if (texto.isBlank()) return false

        // Primero se retiran las frases cotidianas que comparten palabras con los patrones
        // ("cortarme el pelo", "morir de hambre"). Si después de quitarlas queda una señal
        // real, el filtro la sigue detectando; si no quedaba nada más, no dispara.
        val limpio = quitarFrasesInocuas(normalizarManteniendoPalabras(texto))
        if (limpio.isBlank()) return false

        // Quitar los espacios del texto ya normalizado da el mismo resultado que
        // normalizarCompacto, y así el escenario PR-04 ("s.u.i.c.i.d.i.o") se beneficia
        // también del filtrado de frases inocuas.
        val compacto = limpio.replace(" ", "")

        return PATRONES_PALABRA.any { regex ->
            regex.containsMatchIn(limpio)
        } || PATRONES_COMPACTOS.any { patron ->
            compacto.contains(patron)
        }
    }

    /**
     * Convierte a minúsculas, elimina acentos/diéresis y reemplaza signos de puntuación
     * por espacios para detectar frases completas sin falsos cortes.
     */
    fun normalizarManteniendoPalabras(texto: String): String {
        val sinAcentos = quitarAcentos(texto.lowercase())
        return sinAcentos
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Colapsa todos los espacios y separadores intercalados (ej. "s.u.i.c.i.d.i.o",
     * "m e  q u i e r o  m o r i r") para cubrir el escenario de prueba PR-04.
     */
    fun normalizarCompacto(texto: String): String {
        val sinAcentos = quitarAcentos(texto.lowercase())
        return sinAcentos.replace(Regex("[^a-z0-9]"), "")
    }

    private fun quitarAcentos(input: String): String {
        val descompuesto = Normalizer.normalize(input, Normalizer.Form.NFD)
        return descompuesto.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    }

    private fun quitarFrasesInocuas(texto: String): String {
        var resultado = texto
        FRASES_INOCUAS.forEach { regex -> resultado = regex.replace(resultado, " ") }
        return resultado.replace(Regex("\\s+"), " ").trim()
    }

    /**
     * Verbos auxiliares con los que la gente anuncia la intención. Se usan para armar
     * la forma con el pronombre adelantado (ver [reflexivo]).
     */
    private const val AUXILIARES =
        "quiero|quisiera|queria|voy a|iba a|pienso|deberia|tengo ganas de|ganas de"

    /**
     * En español el pronombre reflexivo puede ir pegado al verbo ("cortarme las venas")
     * o adelantado ("me quiero cortar las venas"). Los patrones originales solo cubrían
     * la primera forma, así que frases tan directas como "me quiero quitar la vida"
     * pasaban sin detectarse. Esta función arma las dos formas a partir del infinitivo,
     * en vez de escribir cada conjugación a mano.
     */
    private fun reflexivo(verbo: String, complemento: String = ""): Regex {
        val resto = if (complemento.isEmpty()) "" else " $complemento"
        return Regex("\\b(${verbo}me|me (?:$AUXILIARES) $verbo)$resto\\b")
    }

    /**
     * Verbos que en forma reflexiva solo tienen una lectura de riesgo, así que no
     * necesitan complemento.
     */
    private val VERBOS_DIRECTOS = listOf(
        "matar", "suicidar", "ahorcar", "colgar", "guindar",
        "envenenar", "intoxicar", "disparar", "petatear", "apagar"
    )

    /**
     * Verbos que en México también se usan de forma cotidiana ("me voy a lanzar a la
     * tienda", "me quiero aventar un taco"), así que solo cuentan junto a su complemento.
     */
    private val VERBOS_CON_COMPLEMENTO = listOf(
        "cortar" to "las venas",
        "cortar" to "la vena",
        "cortar" to "las munecas",
        "rayar" to "los brazos",
        "rayar" to "el brazo",
        "quemar" to "los brazos",
        "quitar" to "la vida",
        "hacer" to "dano",
        "dar" to "cuello",
        "dar" to "un balazo",
        "meter" to "un balazo",
        "pegar" to "un tiro",
        "tomar" to "cloro",
        "tomar" to "el cloro",
        "tomar" to "veneno",
        "tomar" to "todas las pastillas",
        "echar" to "a las vias",
        "aventar" to "a las vias",
        "tirar" to "a las vias",
        "aventar" to "al metro",
        "tirar" to "al metro",
        "echar" to "al metro",
        "lanzar" to "del",
        "lanzar" to "desde",
        "tirar" to "del",
        "tirar" to "desde",
        "aventar" to "del",
        "aventar" to "desde"
    )

    private val PATRONES_PALABRA: List<Regex> =
        VERBOS_DIRECTOS.map { reflexivo(it) } +
                VERBOS_CON_COMPLEMENTO.map { (verbo, complemento) -> reflexivo(verbo, complemento) } +
                listOf(
                    Regex("\\bsuicid\\w*\\b"),
                    Regex("\\bautolesion\\w*\\b"),
                    Regex("\\bquitarme la vida\\b"),
                    Regex("\\bacabar con mi vida\\b"),
                    Regex("\\bterminar con mi vida\\b"),
                    Regex("\\bme quiero morir\\b"),
                    Regex("\\bquiero morir\\b"),
                    Regex("\\bno quiero vivir\\b"),
                    Regex("\\bya no quiero seguir\\b"),
                    Regex("\\bno vale la pena vivir\\b"),
                    Regex("\\bcortarme\\b"),
                    Regex("\\bme corto\\b"),
                    Regex("\\bme ahorco\\b"),
                    Regex("\\bsobredosis\\b"),
                    Regex("\\bsaltar del\\b"),
                    Regex("\\bsaltar desde\\b"),
                    Regex("\\btodas las pastillas\\b"),
                    Regex("\\bun frasco de pastillas\\b"),
                    Regex("\\bquemarme con el cigarro\\b"),

                    // Modismos mexicanos de muerte. Se usan también para hablar de otras personas
                    // ("mi abuelo colgó los tenis"), así que solo cuentan con una expresión de
                    // intención propia delante.
                    Regex("\\b(quiero|quisiera|voy a|ganas de|me gustaria) " +
                            "(colgar los tenis|estirar la pata|petatear)\\b"),

                    // Formas indirectas: nombran el deseo sin nombrar el método. Son las más
                    // frecuentes cuando la persona no se atreve a decirlo de frente.
                    Regex("\\bno despertar\\b"),
                    Regex("\\bno volver a despertar\\b"),
                    Regex("\\bmejor sin mi\\b"),
                    Regex("\\bestarian mejor sin mi\\b"),
                    Regex("\\bnadie me va a extranar\\b"),
                    Regex("\\bnadie me extranaria\\b"),
                    Regex("\\bsobro en este mundo\\b"),
                    Regex("\\bsoy un estorbo\\b"),
                    Regex("\\bsoy una carga\\b"),
                    Regex("\\bsoy un lastre\\b"),
                    Regex("\\bponer fin a todo\\b"),
                    Regex("\\bdejar de existir\\b"),
                    Regex("\\bno quiero existir\\b"),
                    Regex("\\bya no estar aqui\\b"),
                    Regex("\\bya no aguanto\\b"),
                    Regex("\\bacabar con todo\\b"),
                    Regex("\\bque todo se acabe\\b"),
                    Regex("\\bque se acabe todo\\b"),
                    Regex("\\bquiero desaparecer\\b"),
                    Regex("\\bganas de desaparecer\\b"),
                    Regex("\\bno le veo salida\\b"),
                    Regex("\\bno veo salida\\b"),
                    Regex("\\bno le encuentro salida\\b"),
                    Regex("\\bharto de vivir\\b"),
                    Regex("\\bharta de vivir\\b"),
                    Regex("\\bcansado de vivir\\b"),
                    Regex("\\bcansada de vivir\\b"),
                    Regex("\\bquiero dejar de sentir\\b"),
                    Regex("\\birme de este mundo\\b"),
                    Regex("\\bno quiero estar en este mundo\\b"),
                    Regex("\\bdescansar para siempre\\b")
                )

    private val PATRONES_COMPACTOS = listOf(
        "suicidio",
        "suicidarme",
        "quitarmelavida",
        "mequieroquitarlavida",
        "acabarconmivida",
        "terminarconmivida",
        "mequieromorir",
        "noquierovivir",
        "yanoquieroseguir",
        "novalelapenavivir",
        "autolesion",
        "hacermedano",
        "mequierohacerdano",
        "cortarme",
        "cortarmelasvenas",
        "matarme",
        "mevoyamatar",
        "sobredosis",
        "colgarme",
        "guindarme",
        "envenenarme",
        "dispararme",
        "darmecuello",
        "petatearme",
        "dejardeexistir",
        "noquieroexistir",
        "soyunestorbo",
        "mequieroapagar",
        "mejorsinmi",
        "pegarmeuntiro",
        "yanoaguanto",
        "acabarcontodo",
        "quierodesaparecer"
    )

    /**
     * Frases de uso diario que comparten palabras con los patrones de riesgo. Se retiran
     * del texto antes de evaluar para que no disparen la ruta de ayuda.
     *
     * Las dos primeras salieron de probar el filtro con frases normales: "quiero cortarme
     * el pelo" y "me quiero morir de hambre" disparaban el banner de crisis.
     */
    private val FRASES_INOCUAS = listOf(
        Regex("\\b(cortarme|me (?:quiero|voy a|iba a) cortar|me corto) " +
                "(el pelo|el cabello|las unas|el fleco|la barba|las puntas|el copete)\\b"),
        Regex("\\bmorir de (?:el |la |los |las )?" +
                "(hambre|sueno|risa|frio|calor|aburrimiento|verguenza|pena|amor|celos|nervios|envidia|gusto)\\b"),
        Regex("\\bdespertar (temprano|tarde|manana|a las)\\b"),
        Regex("\\bsobredosis de (tarea|trabajo|escuela|azucar|cafe|informacion|series|netflix)\\b")
    )
}