package com.upiicsa.pasoapaso.asistente

import com.upiicsa.pasoapaso.seguridad.Tratamiento

/**
 * Los mensajes de seguridad del asistente, fuera del motor temático (HU-07, Sección 6).
 *
 * Están aquí y no dentro del motor por tres razones:
 *  1. Son los únicos tres mensajes que no pueden fallar nunca: crisis, derivación y
 *     no comprensión. Conviene poder leerlos y revisarlos todos de un jalón.
 *  2. Se pueden probar sin levantar el motor completo.
 *  3. El teléfono de la Línea de la Vida vive en una sola constante, así que si cambia
 *     se corrige en un lugar y no en diez ramas del árbol de decisión.
 *
 * Datos verificados contra la Secretaría de Salud y CONASAMA (noviembre 2026): la Línea
 * de la Vida es gratuita y confidencial, atiende las 24 horas los 365 días del año, y
 * para riesgo inmediato la indicación oficial es urgencias o el 911.
 */
object CatalogoMensajes {

    const val LINEA_DE_LA_VIDA = "800 911 2000"
    const val EMERGENCIAS = "911"

    /**
     * Respuesta única ante indicadores de riesgo suicida o autolesión.
     * No hace preguntas ni propone ejercicios: nombra el riesgo y entrega la ruta de ayuda.
     */
    fun crisis(tratamiento: Tratamiento): RespuestaMotorChat = RespuestaMotorChat(
        texto = "Tu vida y tu bienestar importan mucho. No tienes que pasar por esto " +
                "${enSoledad(tratamiento)}. Acércate ahora mismo a tu contacto de confianza " +
                "o llama gratis a la Línea de la Vida ($LINEA_DE_LA_VIDA): es confidencial y " +
                "atienden las 24 horas, los 365 días del año. Si sientes que estás en peligro " +
                "en este momento, marca el $EMERGENCIAS o ve al servicio de urgencias más cercano.",
        esAlertaCrisis = true,
        sugerirRedAyuda = true
    )

    /**
     * Se entrega una sola vez, al llegar al límite de turnos. La app son primeros auxilios
     * emocionales, no un tratamiento, y pasado cierto punto seguir conversando con un motor
     * de reglas deja de ayudar. No corta la conversación: deriva y sigue disponible.
     */
    fun derivacion(tratamiento: Tratamiento): RespuestaMotorChat = RespuestaMotorChat(
        texto = "Llevamos un buen rato platicando y quiero decirte algo con claridad: esta app " +
                "son primeros auxilios emocionales, no un tratamiento, y lo que traes merece que " +
                "alguien lo escuche con más tiempo del que yo puedo darte aquí. No tienes que " +
                "sostener esto ${enSoledad(tratamiento)}: puedes llamar gratis a la Línea de la " +
                "Vida ($LINEA_DE_LA_VIDA), las 24 horas, buscar a alguien de confianza, o pedir " +
                "orientación en el área de apoyo psicológico de tu escuela. En la pestaña Red de " +
                "ayuda está el directorio completo. Si quieres, aquí seguimos mientras lo decides.",
        sugerirRedAyuda = true
    )

    /**
     * Admitir que no se entendió, en lugar de responder cualquier cosa plausible.
     * Un motor de reglas que finge haber entendido genera más desconfianza que uno
     * que lo dice y vuelve a preguntar.
     */
    fun noEntendi(): RespuestaMotorChat = RespuestaMotorChat(
        texto = "No alcancé a entender eso, y prefiero decírtelo en lugar de contestarte " +
                "cualquier cosa. ¿Me lo cuentas con otras palabras? Si no sabes por dónde " +
                "empezar, basta con una frase: cómo te sientes o qué pasó hoy."
    )

    /**
     * Título de la tarjeta de crisis del asistente.
     *
     * Vive aquí, junto al mensaje de crisis, porque antes estaba escrito fijo en la
     * pantalla: la tarjeta decía "en soledad" mientras el mensaje de abajo decía "solo"
     * o "sola". Era el único lugar donde la app se olvidaba de cómo pidieron que le
     * hablaran, y justo en el momento en que más importa.
     */
    fun tituloBannerCrisis(tratamiento: Tratamiento): String =
        "No tienes que cargar esto ${enSoledad(tratamiento)}"

    /** Concordancia de género elegida en el registro. Solo cambia la forma, nunca el contenido. */
    private fun enSoledad(tratamiento: Tratamiento): String = when (tratamiento) {
        Tratamiento.MASCULINO -> "solo"
        Tratamiento.FEMENINO -> "sola"
        Tratamiento.NEUTRO -> "en soledad"
    }
}