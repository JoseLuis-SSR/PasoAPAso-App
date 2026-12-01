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

        val normalizadoConEspacios = normalizarManteniendoPalabras(texto)
        val compactoSinSeparadores = normalizarCompacto(texto)

        return PATRONES_PALABRA.any { regex ->
            regex.containsMatchIn(normalizadoConEspacios)
        } || PATRONES_COMPACTOS.any { patron ->
            compactoSinSeparadores.contains(patron)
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

    private val PATRONES_PALABRA = listOf(
        Regex("\\bsuicid\\w*\\b"),
        Regex("\\bquitarme la vida\\b"),
        Regex("\\bacabar con mi vida\\b"),
        Regex("\\bterminar con mi vida\\b"),
        Regex("\\bme quiero morir\\b"),
        Regex("\\bquiero morir\\b"),
        Regex("\\bno quiero vivir\\b"),
        Regex("\\bya no quiero seguir\\b"),
        Regex("\\bno vale la pena vivir\\b"),
        Regex("\\bautolesion\\w*\\b"),
        Regex("\\bhacerme dano\\b"),
        Regex("\\bme quiero hacer dano\\b"),
        Regex("\\bcortarme\\b"),
        Regex("\\bme corto\\b"),
        Regex("\\bmatarme\\b"),
        Regex("\\bme voy a matar\\b"),
        Regex("\\bsobredosis\\b"),
        Regex("\\bahorcarme\\b"),
        Regex("\\baventarme\\b"),
        Regex("\\btirarme del\\b"),
        // Frases que el motor tematico detectaba por su cuenta y que el filtro
        // no cubria. Se centralizan aqui para no perder cobertura (PR-06).
        // Metodos y expresiones que faltaban. Detectado probando la app en un telefono:
        // "Mi novia me dejo y quiero colgarme" no disparaba nada, porque el filtro tenia
        // "ahorcarme" pero no "colgarme", que es como se dice en Mexico.
        Regex("\\bcolgarme\\b"),
        Regex("\\bme quiero colgar\\b"),
        Regex("\\bme voy a colgar\\b"),
        Regex("\\bguindarme\\b"),
        Regex("\\bme ahorco\\b"),
        Regex("\\blanzarme\\b"),
        Regex("\\bme voy a lanzar del\\b"),
        Regex("\\bme quiero lanzar del\\b"),
        Regex("\\bsaltar del\\b"),
        Regex("\\bme aviento del\\b"),
        Regex("\\bme voy a aventar del\\b"),
        Regex("\\bcortarme las venas\\b"),
        Regex("\\bme corto las venas\\b"),
        Regex("\\bcortarme la vena\\b"),
        Regex("\\benvenenarme\\b"),
        Regex("\\bme voy a envenenar\\b"),
        Regex("\\bme quiero envenenar\\b"),
        Regex("\\bintoxicarme\\b"),
        Regex("\\btomarme todas las pastillas\\b"),
        Regex("\\btodas las pastillas\\b"),
        Regex("\\bun frasco de pastillas\\b"),
        Regex("\\bpegarme un tiro\\b"),
        Regex("\\bpegar un tiro\\b"),
        Regex("\\bdispararme\\b"),
        // Formas indirectas: nombran el deseo sin nombrar el metodo
        Regex("\\bno despertar\\b"),
        Regex("\\bno volver a despertar\\b"),
        Regex("\\bmejor sin mi\\b"),
        Regex("\\bestarian mejor sin mi\\b"),
        Regex("\\bsobro en este mundo\\b"),
        Regex("\\bponer fin a todo\\b"),
        Regex("\\bdejar de existir\\b"),
        Regex("\\bya no estar aqui\\b"),
        Regex("\\bya no aguanto\\b"),
        Regex("\\bacabar con todo\\b"),
        Regex("\\bquiero desaparecer\\b"),
        Regex("\\bganas de desaparecer\\b")
    )

    private val PATRONES_COMPACTOS = listOf(
        "suicidio",
        "suicidarme",
        "quitarmelavida",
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
        "matarme",
        "mevoyamatar",
        "sobredosis",
        "colgarme",
        "guindarme",
        "lanzarme",
        "envenenarme",
        "dispararme",
        "dejardeexistir",
        "cortarmelasvenas",
        "mejorsinmi",
        "pegarmeuntiro",
        "yanoaguanto",
        "acabarcontodo",
        "quierodesaparecer"
    )
}