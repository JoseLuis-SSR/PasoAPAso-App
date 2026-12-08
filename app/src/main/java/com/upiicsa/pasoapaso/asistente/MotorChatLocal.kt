package com.upiicsa.pasoapaso.asistente

import com.upiicsa.pasoapaso.asistente.PersonalidadAsistente.Tema
import com.upiicsa.pasoapaso.seguridad.CrisisFilter
import com.upiicsa.pasoapaso.seguridad.Tratamiento

/**
 * Motor conversacional local (HU-07, CU-05).
 *
 * Decide QUÉ tema trae la persona y en QUÉ punto va la conversación; el contenido de las
 * respuestas vive en PersonalidadAsistente. Corre entero en el teléfono, sin red y sin
 * llamar a ningún servicio externo.
 */
class MotorChatLocal : MotorChatAsistente {

    private var ultimoTema: Tema = Tema.GENERAL
    private val vecesPorTema = mutableMapOf<Tema, Int>()

    override fun procesarMensaje(
        mensajeUsuario: String,
        tratamiento: Tratamiento
    ): RespuestaMotorChat {
        val tema = clasificar(mensajeUsuario)
        val etapa = (vecesPorTema[tema] ?: 0) + 1
        vecesPorTema[tema] = etapa
        ultimoTema = tema

        val eco = PersonalidadAsistente.ECO[tema]
            ?: PersonalidadAsistente.ECO[Tema.GENERAL]
            ?: "lo que traes en mente"

        val respuesta = PersonalidadAsistente.responder(tema, etapa, tratamiento, eco)
        return RespuestaMotorChat(
            texto = respuesta.texto,
            sugerirRedAyuda = respuesta.sugerirRedAyuda
        )
    }

    override fun reiniciarConversacion() {
        ultimoTema = Tema.GENERAL
        vecesPorTema.clear()
    }

    /** Expuesto para las pruebas: permite comprobar la clasificación sin leer el texto. */
    fun clasificar(mensaje: String): Tema {
        val texto = " " + CrisisFilter.normalizarManteniendoPalabras(mensaje) + " "
        val palabras = texto.trim().split(" ").filter { it.isNotBlank() }

        val puntajes = mutableMapOf<Tema, Int>()
        for (tema in Tema.entries) {
            val claves = PersonalidadAsistente.CLAVES[tema] ?: continue
            var puntaje = 0
            for (clave in claves) {
                if (texto.contains(" ${clave.frase} ")) puntaje += clave.peso
            }
            if (puntaje > 0) puntajes[tema] = puntaje
        }

        // Refuerzo por modismos, raíces y typos para consumo / recaída
        if (
            contieneFrase(texto, MODISMOS_CONSUMO_AMPLIADOS) ||
            contieneFrase(texto, MODISMOS_RECAIDA_AMPLIADOS) ||
            coincideRaizOTypo(palabras, texto, RAICES_Y_TYPOS_CONSUMO) ||
            coincideRaizOTypo(palabras, texto, RAICES_Y_TYPOS_RECAIDA)
        ) {
            val esRecaida = contieneFrase(texto, MODISMOS_RECAIDA_AMPLIADOS) ||
                    coincideRaizOTypo(palabras, texto, RAICES_Y_TYPOS_RECAIDA)
            val temaConsumo = if (esRecaida) Tema.RECAIDA else Tema.ANTOJO
            puntajes[temaConsumo] = (puntajes[temaConsumo] ?: 0) + 4
        }

        // Refuerzo por modismos, raíces y typos para malestar emocional / ansiedad / tristeza / enojo
        if (
            contieneFrase(texto, MODISMOS_MALESTAR_AMPLIADOS) ||
            coincideRaizOTypo(palabras, texto, RAICES_Y_TYPOS_MALESTAR)
        ) {
            puntajes[Tema.ANSIEDAD] = (puntajes[Tema.ANSIEDAD] ?: 0) + 3
        }

        // Refuerzo para autodesprecio coloquial
        if (contieneFrase(texto, MODISMOS_AUTODESPRECIO_AMPLIADOS)) {
            puntajes[Tema.AUTODESPRECIO] = (puntajes[Tema.AUTODESPRECIO] ?: 0) + 3
        }

        // Refuerzo para mejoría o avance
        if (
            contieneFrase(texto, MODISMOS_MEJORIA_AMPLIADOS) ||
            coincideRaizOTypo(palabras, texto, RAICES_Y_TYPOS_MEJORIA)
        ) {
            val noEsNegacion = !texto.contains(" no me siento bien ") &&
                    !texto.contains(" no estoy bien ") &&
                    !texto.contains(" no he estado bien ")
            if (noEsNegacion) {
                puntajes[Tema.MEJORIA] = (puntajes[Tema.MEJORIA] ?: 0) + 3
            }
        }

        // El consumo gana aunque sume menos puntos.
        TEMAS_DE_CONSUMO.firstOrNull { puntajes.containsKey(it) }?.let { return it }

        var mejorTema: Tema? = null
        var mejorPuntaje = 0
        for (tema in Tema.entries) {
            val puntaje = puntajes[tema] ?: continue
            if (puntaje > mejorPuntaje) {
                mejorPuntaje = puntaje
                mejorTema = tema
            }
        }

        if (mejorTema != null) return mejorTema

        return if (ultimoTema != Tema.GENERAL && texto.trim() in CONTINUACIONES) {
            ultimoTema
        } else {
            Tema.GENERAL
        }
    }

    private fun contieneFrase(textoConEspacios: String, frases: Set<String>): Boolean {
        return frases.any { frase -> textoConEspacios.contains(" $frase ") }
    }

    private fun coincideRaizOTypo(
        palabras: List<String>,
        textoConEspacios: String,
        patrones: Set<String>
    ): Boolean {
        if (patrones.any { patron -> !patron.contains(" ") && palabras.any { it.startsWith(patron) } }) {
            return true
        }
        return patrones.any { patron -> patron.contains(" ") && textoConEspacios.contains(patron) }
    }

    companion object {
        private val CONTINUACIONES = setOf(
            "si", "no", "no se", "tal vez", "quiza", "mas o menos", "supongo",
            "puede ser", "creo que si", "creo que no", "pues si", "pues no",
            "ya", "aja", "exacto", "eso", "igual", "un poco", "mucho", "bastante",
            "nada", "todo", "no mucho", "algo asi", "si mas o menos", "ni idea"
        )

        private val TEMAS_DE_CONSUMO = listOf(Tema.ANTOJO, Tema.RECAIDA)

        private val MODISMOS_CONSUMO_AMPLIADOS = setOf(
            "ponerme hasta atras", "ponerme hasta las chanclas", "hasta el culo",
            "hasta las manitas", "hasta el cepillo", "hasta el tronco",
            "peda", "irse de peda", "andar pedo", "pistear", "chupar", "pisteando",
            "cruda", "cruda moral", "chela", "cheve", "fria", "caguama", "pomo",
            "chupirul", "caballito", "mala copa", "hacer el after", "conectarse",
            "curarsela", "teporocho", "borrachales", "guacarear", "vomitar el alma",
            "apagon", "borrar casete", "se me borre el cassette", "mota", "yesca",
            "mostaza", "porro", "churro", "gallo", "toque", "toques", "bacha",
            "pacheco", "grifo", "andar en el avion", "volar", "el monchis",
            "la palida", "perico", "blanca", "caspa", "pase", "linea", "raquetazo",
            "grapa", "lavada", "criko", "cristal", "hielo", "foco", "foquear",
            "prender el foco", "piedra", "chemo", "activo", "resistol", "mona",
            "monearse", "tacha", "acido", "ajo", "cuadro", "hongos", "ninos santos",
            "tusi", "cocaina rosa", "chiva", "heroica", "fierro", "aguja", "pico",
            "malilla", "el bajon", "malviajarse", "tecato", "junkie", "crikozo",
            "tirador", "conecte", "dealer", "tiendita", "punto", "anexo", "granja",
            "escuadron de la muerte", "piquete", "piquetito", "aguas locas",
            "tonayan", "charanda", "pedo cruzado", "andar bien duro",
            "churro de canela", "oregano", "kush", "hidroponica", "exo",
            "pastillas", "chocho", "quemar patas al diablo", "quemarle las patas al diablo",
            "quedarse en el viaje", "probar esas cosas de nuevo", "ganas de consumir",
            "el diablito", "me tiembla", "sed de la mala", "un viajecito",
            "una despedida del vicio", "volver a darle", "ganas de fumar",
            "ganas de tomar", "ganas de usar", "quiero consumir", "me muero por un",
            "no aguanto las ganas", "me anda llamando", "me anda llamando el pomo",
            "andaba pisteando", "me quiero poner pedo", "me quiero poner bien pedo",
            "andar grifo", "andar pacheco", "darse un pase", "darse un toque",
            "darle al foco", "darle al cristal", "darle a la piedra", "darle al chemo",
            "darle al activo", "darle a las pastas", "ganas de meterme algo",
            "ganas de darle", "ganas de pistear", "ganas de chelear",
            "sin probar esas sustancias", "probar sustancias", "ganas de probar",
            "buscando quien me venda la felicidad", "volver a sentir ese rush",
            "ando bien erizo", "ando malilla"
        )

        private val RAICES_Y_TYPOS_CONSUMO = setOf(
            "sustanci", "sustanc", "drog", "drgas", "dorgas", "consum", "consuir",
            "consumr", "antoj", "antjo", "abstinenc", "borrach", "piste",
            "pisteando", "pistear", "chela", "cheve", "caguam", "pomo", "cruda",
            "guacar", "gallit", "toque", "bacha", "mota", "churrit", "pachec",
            "grif", "monch", "palid", "peric", "pase", "grapa", "crik", "cristal",
            "foco", "foqu", "foqear", "piedr", "chemo", "activ", "mona", "mone",
            "tach", "acido", "hong", "tusi", "chiva", "malill", "malviaj",
            "malviajarse", "tecat", "anex", "pastas", "choch", "vicio", "erizo",
            "fumar", "inhalar", "tonayan", "charand"
        )

        private val MODISMOS_RECAIDA_AMPLIADOS = setOf(
            "recai", "ya recai", "otra vez recai", "recaida", "recaidas", "recaido",
            "volvi a consumir", "volvi a caer", "ya volvi a caer", "rompi mi racha",
            "me gano la tentacion", "termine pisteando", "la cague y volvi",
            "ya la cague volvi a consumir", "no pude aguantar las ganas y me meti",
            "ya la cague", "la cague otra vez", "volvi a tomar", "volvi a fumar",
            "volvi a caer en lo mismo", "me deje llevar", "cai de nuevo",
            "otra vez cai", "ya valio la racha", "se me fue la racha",
            "volvi a darle", "volvi a foquear", "volvi a tomar un pase",
            "volvi a meterme", "volvi a pistear", "me volvi a poner pedo",
            "me volvi a poner hasta atras", "volvi a las andadas",
            "regrese al consumo", "regrese a consumir", "regrese a tomar",
            "regrese a fumar", "perdi el control y consumi", "cai en la tentacion",
            "me gano el antojo y consumi", "no aguante y volvi a caer",
            "volvi a probar", "volvi a caer en el vicio", "me volvi a malviajar",
            "otra vez en el hoyo", "me volvi a echar un pase", "me volvi a dar un toque",
            "me volvi a poner hasta las chanclas", "me volvi a poner hasta el culo",
            "volvi a pistear de mas", "volvi a tomar alcohol", "volvi a drogarme",
            "volvi a fumar mota", "volvi a darle al foco", "volvi a darle al cristal",
            "volvi a darle a la piedra", "volvi a darle al chemo", "volvi a darle al activo",
            "volvi a tomar pastas", "me gano el impulso y consumi", "cai otra vez",
            "se me cayo la racha", "perdi la racha", "otra vez tropezando con lo mismo"
        )

        private val RAICES_Y_TYPOS_RECAIDA = setOf(
            "recai", "recaid", "recia", "volbi a caer", "volbi a consumir",
            "volvi a caerr", "rompi mi rcha", "cai de nvo"
        )

        private val MODISMOS_MALESTAR_AMPLIADOS = setOf(
            "aguitado", "aguitada", "andar aguitado", "aguitarse",
            "bajoneado", "bajoneada", "andar bajoneado", "tener el bajon",
            "andar en la depre", "estar hundido", "estar en el hoyo",
            "encabronado", "encabronadisimo", "emputado", "desmadre en la cabeza",
            "de la verga", "de la chingada", "de la fregada", "valer madres",
            "ya valio verga", "me lleva la chingada", "traer el alma en un hilo",
            "tener el corazon apachurrado", "estar hecho pedazos", "destrozado",
            "no hallar la puerta", "ver todo negro", "estar mal de la chompa",
            "estar tocado", "patinarle el coco", "irsele las cabras", "tronarse",
            "darle el patatus", "darle el soponcio", "comerse las unas",
            "andar de nervios", "traer el diablo adentro", "estar bloqueado",
            "estar apagado", "darle vueltas al asunto", "andar bien sad",
            "modo avion", "desaparecerse", "tener la pila baja", "estar quemado",
            "no dar una", "traer la nube negra encima", "irse a pique",
            "quedarse en blanco", "tener el alma rota", "pedir esquina",
            "no puedo dormir", "estoy a nada de explotar", "me siento vacio",
            "me siento vacia", "tengo el pecho hecho un nudo", "me siento una carga",
            "no tengo con quien hablar", "nadie me entiende", "sentido mal",
            "me he sentido mal", "siento mal", "no puedo seguir", "no puedo mas",
            "mal estos dias", "me siento mal estos dias", "me siento de la patada",
            "me siento fatal", "me siento horrible", "estoy hasta la madre de todo",
            "me tiene hasta la madre", "ya no aguanto", "ando bien mal",
            "me siento muy mal", "no puedo apagar mi cerebro", "traigo una tristeza"
        )

        private val RAICES_Y_TYPOS_MALESTAR = setOf(
            "ansied", "ansiedd", "ansios", "estres", "estrs", "trist", "trsite",
            "deprim", "bajonead", "aguitad", "encabronad", "emputad", "enojad",
            "coraj", "frustrad", "culp", "soledad", "angusti", "panico", "saturad",
            "abrumad", "cansad", "agotad", "quemad", " mla ", "sentido mla",
            "me he sentido mla", "no peudo dormir", "no peudo seguir"
        )

        private val MODISMOS_AUTODESPRECIO_AMPLIADOS = setOf(
            "soy bien pendejo", "soy bien pendeja", "estoy bien pendejo",
            "estoy bien pendeja", "soy pendejo", "soy pendeja", "estoy pendejo",
            "estoy pendeja", "soy bien menso", "soy bien mensa", "estoy bien menso",
            "estoy bien mensa", "soy bien tonto", "soy bien tonta", "soy bien idiota",
            "soy bien estupido", "soy bien inutil", "soy bien wey", "soy bien guey",
            "me odio", "no sirvo para nada", "soy un fracaso", "soy una basura",
            "soy un inutil", "todos me odian", "nadie me quiere", "soy lo peor",
            "doy asco", "soy un asco", "no valgo nada", "soy un estorbo",
            "no dar una", "soy un chivo expiatorio"
        )

        private val MODISMOS_MEJORIA_AMPLIADOS = setOf(
            "ya me siento mejor", "ya estoy mejor", "ya estoy mas tranquilo",
            "ya estoy mas tranquila", "ya se me bajo", "ya me calme",
            "ya logre calmarme", "ya paso el antojo", "aguante las ganas",
            "no consumi", "sigo limpio", "sigo limpia", "me he sentido bien estos dias",
            "me he sentido bien", "me siento mas ligero", "me siento mas ligera",
            "salir del hoyo", "sali del hoyo", "levantar el animo", "levante el animo",
            "ya se me quito el bajon", "ya se me quito la cruda", "ya pase la cruda",
            "ya se me paso la malilla", "ya baje el ritmo", "ya respire hondo",
            "ya pude dormir", "dormi bien hoy", "me siento mas estable",
            "voy avanzando", "sigo firme", "no cai en la tentacion",
            "le gane al antojo", "supere el antojo", "ya me siento con mas fuerza",
            "ya me siento con mas animo", "ya estoy mas sereno", "ya estoy mas serena",
            "ya estoy mas calmado", "ya estoy mas calmada", "ya me siento aliviado",
            "ya me siento aliviada", "hoy estuve mas tranquilo", "hoy estuve mas tranquila",
            "ya me siento en calma", "ya me siento bien", "ya estoy bien"
        )

        private val RAICES_Y_TYPOS_MEJORIA = setOf(
            "mejor", "mejro", "calmad", "tranquil", "tranquio", "calamdo",
            "aliviad", "seren"
        )
    }
}