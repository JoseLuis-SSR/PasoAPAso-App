package com.upiicsa.pasoapaso.asistente

import com.upiicsa.pasoapaso.seguridad.CrisisFilter
import com.upiicsa.pasoapaso.seguridad.Tratamiento

class ContencionChatEngine(
    private val motorTematico: MotorChatAsistente,
    private val limiteDeTurnos: Int = LIMITE_DE_TURNOS
) : MotorChatAsistente {

    private var turno = 0
    private var derivacionEntregada = false
    private var huboSenalRiesgoOConsumo = false
    private var advertenciasLimite = 0

    private val indicesRespuesta = mutableMapOf<String, Int>()
    private val ultimaRespuestaPorClave = mutableMapOf<String, String>()

    val turnosConsumidos: Int
        get() = turno

    override fun procesarMensaje(
        mensajeUsuario: String,
        tratamiento: Tratamiento
    ): RespuestaMotorChat {
        turno++

        val normalizado = " " + CrisisFilter.normalizarManteniendoPalabras(mensajeUsuario) + " "
        val cierreTrato = when (tratamiento) {
            Tratamiento.MASCULINO -> "solo"
            Tratamiento.FEMENINO -> "sola"
            Tratamiento.NEUTRO -> "en soledad"
        }
        val adjetivoTranquilo = when (tratamiento) {
            Tratamiento.MASCULINO -> "tranquilo"
            Tratamiento.FEMENINO -> "tranquila"
            Tratamiento.NEUTRO -> "en calma"
        }

        if (
            CrisisFilter.contieneRiesgo(mensajeUsuario) ||
            coincide(normalizado, FRASES_CRISIS_EXTRA, RAICES_CRISIS, TYPOS_CRISIS)
        ) {
            huboSenalRiesgoOConsumo = true
            advertenciasLimite = 0
            return CatalogoMensajes.crisis(tratamiento)
        }

        if (!esInteligible(mensajeUsuario)) {
            return CatalogoMensajes.noEntendi()
        }

        val esRecaida = coincide(normalizado, FRASES_RECAIDA_AMPLIADA, RAICES_RECAIDA, TYPOS_RECAIDA)
        val esConsumo = esRecaida || coincide(normalizado, FRASES_CONSUMO_AMPLIADA, RAICES_CONSUMO, TYPOS_CONSUMO)
        val esAutodesprecioColoquial = esAutodesprecioColoquial(normalizado)
        val esMalestarReal = coincide(
            normalizado,
            FRASES_MALESTAR_AMPLIADA,
            RAICES_MALESTAR,
            TYPOS_MALESTAR
        ) && !esAutodesprecioColoquial

        val esMejoria = coincide(
            normalizado,
            FRASES_MEJORIA_AMPLIADA,
            RAICES_MEJORIA,
            TYPOS_MEJORIA
        ) && !esConsumo && !esMalestarReal &&
                !normalizado.contains(" no me siento bien ") &&
                !normalizado.contains(" no estoy bien ") &&
                !normalizado.contains(" no he estado bien ")

        if (esConsumo) {
            huboSenalRiesgoOConsumo = true
        }

        if ((esConsumo || esMalestarReal || esAutodesprecioColoquial || esMejoria) && advertenciasLimite > 0) {
            advertenciasLimite = 0
        }

        if (
            huboSenalRiesgoOConsumo &&
            coincide(normalizado, FRASES_MINIMIZACION_POST_RIESGO, emptySet(), TYPOS_MINIMIZACION)
        ) {
            val texto = siguienteVariante("post_riesgo", RESPUESTAS_POST_RIESGO)
                .replace("{tranquilo}", adjetivoTranquilo)
                .replace("{solo}", cierreTrato)
            return RespuestaMotorChat(
                texto = texto,
                sugerirRedAyuda = true
            )
        }

        if (coincide(normalizado, FRASES_VIOLENCIA_AMPLIADA, RAICES_VIOLENCIA, TYPOS_VIOLENCIA)) {
            advertenciasLimite++
            val texto = if (advertenciasLimite == 1) {
                siguienteVariante("violencia_1", RESPUESTAS_VIOLENCIA_NIVEL_1)
            } else {
                siguienteVariante("violencia_2", RESPUESTAS_VIOLENCIA_NIVEL_2)
            }
            return RespuestaMotorChat(
                texto = texto.replace("{solo}", cierreTrato),
                sugerirRedAyuda = false
            )
        }

        if (coincide(normalizado, FRASES_ALBUR_SEXUAL_AMPLIADA, RAICES_SEXUAL_Y_TROLEO, TYPOS_SEXUAL_Y_ALBUR)) {
            advertenciasLimite++
            val texto = if (advertenciasLimite == 1) {
                siguienteVariante("sexual_1", RESPUESTAS_SEXUAL_NIVEL_1)
            } else {
                siguienteVariante("sexual_2", RESPUESTAS_SEXUAL_NIVEL_2)
            }
            return RespuestaMotorChat(
                texto = texto.replace("{solo}", cierreTrato),
                sugerirRedAyuda = false
            )
        }

        if (turno >= limiteDeTurnos && !derivacionEntregada) {
            derivacionEntregada = true
            return CatalogoMensajes.derivacion(tratamiento)
        }

        if (esAutodesprecioColoquial) {
            val texto = siguienteVariante("autodesprecio_col", RESPUESTAS_AUTODESPRECIO_COLOQUIAL)
                .replace("{solo}", cierreTrato)
            return RespuestaMotorChat(texto = texto, sugerirRedAyuda = false)
        }

        if (esMejoria) {
            val texto = siguienteVariante("mejoria", RESPUESTAS_MEJORIA_AMPLIADAS)
                .replace("{tranquilo}", adjetivoTranquilo)
                .replace("{solo}", cierreTrato)
            return RespuestaMotorChat(texto = texto, sugerirRedAyuda = false)
        }

        if (esConsumo) {
            val texto = if (esRecaida) {
                siguienteVariante("recaida", RESPUESTAS_RECAIDA_AMPLIADAS)
            } else {
                siguienteVariante("craving", RESPUESTAS_CRAVING_AMPLIADAS)
            }
            return RespuestaMotorChat(
                texto = texto.replace("{solo}", cierreTrato).replace("{tranquilo}", adjetivoTranquilo),
                sugerirRedAyuda = false
            )
        }

        if (esMalestarReal) {
            val texto = siguienteVariante("malestar", RESPUESTAS_MALESTAR_EMOCIONAL)
                .replace("{solo}", cierreTrato)
                .replace("{tranquilo}", adjetivoTranquilo)
            return RespuestaMotorChat(texto = texto, sugerirRedAyuda = false)
        }

        if (advertenciasLimite > 0 && motorTematico is MotorChatLocal) {
            val temaDetectado = motorTematico.clasificar(mensajeUsuario)
            if (temaDetectado == PersonalidadAsistente.Tema.GENERAL) {
                return RespuestaMotorChat(
                    texto = siguienteVariante("recordatorio_limite", RESPUESTAS_RECORDATORIO_LIMITE)
                        .replace("{solo}", cierreTrato),
                    sugerirRedAyuda = false
                )
            }
        }

        if (motorTematico is MotorChatLocal) {
            val tema = motorTematico.clasificar(mensajeUsuario)
            if (tema == PersonalidadAsistente.Tema.GENERAL) {
                return RespuestaMotorChat(
                    texto = siguienteVariante("general_abierto", RESPUESTAS_APERTURA_VARIADAS)
                        .replace("{solo}", cierreTrato),
                    sugerirRedAyuda = false
                )
            }
        }

        return motorTematico.procesarMensaje(mensajeUsuario, tratamiento)
    }

    override fun reiniciarConversacion() {
        turno = 0
        derivacionEntregada = false
        huboSenalRiesgoOConsumo = false
        advertenciasLimite = 0
        indicesRespuesta.clear()
        ultimaRespuestaPorClave.clear()
        motorTematico.reiniciarConversacion()
    }

    private fun esAutodesprecioColoquial(normalizado: String): Boolean {
        val patrones = listOf(
            " soy bien pendej", " estoy bien pendej", " soy pendej", " estoy pendej",
            " soy bien mens", " estoy bien mens", " soy bien tont", " estoy bien tont",
            " soy bien idiota", " estoy bien idiota", " soy bien estupido", " estoy bien estupido",
            " soy bien inutil", " estoy bien inutil", " soy bien wey", " estoy bien wey",
            " soy bien guey", " estoy bien guey", " no doy una ", " soy un chivo expiatorio "
        )
        return patrones.any { normalizado.contains(it) }
    }

    private fun siguienteVariante(clave: String, opciones: List<String>): String {
        if (opciones.isEmpty()) return ""
        if (opciones.size == 1) return opciones.first()

        var idx = indicesRespuesta[clave] ?: 0
        var candidata = opciones[idx % opciones.size]
        val ultima = ultimaRespuestaPorClave[clave]

        if (candidata == ultima) {
            idx++
            candidata = opciones[idx % opciones.size]
        }

        indicesRespuesta[clave] = idx + 1
        ultimaRespuestaPorClave[clave] = candidata
        return candidata
    }

    private fun coincide(
        textoConEspacios: String,
        frasesExactas: Set<String>,
        raices: Set<String>,
        typosYVariantes: Set<String>
    ): Boolean {
        if (frasesExactas.any { item -> textoConEspacios.contains(" $item ") }) return true
        if (typosYVariantes.any { variante -> textoConEspacios.contains(variante) }) return true
        if (raices.isEmpty()) return false

        val palabras = textoConEspacios.trim().split(" ").filter { it.isNotBlank() }
        return palabras.any { palabra ->
            raices.any { raiz -> palabra.startsWith(raiz) }
        }
    }

    private fun esInteligible(mensaje: String): Boolean {
        val normalizado = CrisisFilter.normalizarManteniendoPalabras(mensaje)
        val letras = normalizado.filter { it.isLetter() }

        if (letras.isEmpty()) return false
        if (letras.none { it in VOCALES }) return false

        val palabras = normalizado.split(" ").filter { it.isNotBlank() }
        if (palabras.size == 1 && palabras[0].length >= 2 && palabras[0].toSet().size == 1) return false
        if (palabras.size <= 2 && palabras.all { it.length == 1 }) return false

        return true
    }

    companion object {
        const val LIMITE_DE_TURNOS = 24
        private val VOCALES = setOf('a', 'e', 'i', 'o', 'u')

        private val RESPUESTAS_AUTODESPRECIO_COLOQUIAL = listOf(
            "A ver, bájale un poco a darte tan duro; no te voy a juzgar ni a soltar una frase de taza. ¿Qué pasó exactamente para que te hables así ahorita?",
            "Se oye bien pesado cómo te estás tratando. No te voy a regañar, pero sí quiero saber qué pasó para que te sientas así ahorita.",
            "No te voy a dar la razón cuando te hablas así, pero tampoco te voy a sermonear. ¿Qué fue lo que te hizo sentir mal o frustrado hoy?",
            "Entiendo el coraje o la frustración del momento, pero insultarte así no resuelve lo que pasó. ¿Qué fue lo que te salió mal o te pesó hoy?",
            "Que hayas tenido un tropiezo o un mal rato no te define por completo. ¿Qué es lo que te tiene pegándote tan fuerte hoy?"
        )

        private val RESPUESTAS_VIOLENCIA_NIVEL_1 = listOf(
            "A ver, pausa ahí: ¿esto es cotorreo para calar el chat o de verdad traes un coraje o un problema fuerte encima? Este espacio es únicamente para apoyo emocional y temas de adicciones o consumo, así que no le entro a bromas de violencia ni temas delictivos. Si algo te hizo explotar hoy, dime qué está pasando en realidad.",
            "Freno un segundo: ¿lo dices en plan de broma para probar cómo respondo o sí traes una bronca seria que te tiene al límite? Aquí no seguimos juegos ni temas de violencia o delitos; este chat es solo para acompañarte en lo emocional o con temas de consumo. ¿Qué fue lo que te sacó de quicio hoy?",
            "Antes de seguir, aclaremos algo: ¿es puro humor pesado o de verdad estás cargando con mucho coraje ahorita? Este espacio existe solo para hablar de cómo te sientes emocionalmente o de temas de adicciones y consumo, no para violencia ni amenazas. Si quieres desahogar lo que te tiene así, aquí te leo."
        )

        private val RESPUESTAS_VIOLENCIA_NIVEL_2 = listOf(
            "Ya te comenté que aquí no le entramos a amenazas, violencia ni bromas pesadas. Si quieres hablar en serio sobre cómo te sientes emocionalmente o algún tema de consumo, aquí seguimos; de lo contrario, no puedo continuar ese tema.",
            "Sigo firme en el límite: este espacio no es para hablar de agresiones, delitos ni humor violento. Cuando quieras aterrizar cómo estás emocionalmente o trabajar algún tema de adicciones, le entramos.",
            "No voy a seguir ese hilo de violencia o bromas pesadas. Si detrás de todo ese ruido hay enojo, estrés o ganas de consumir, dime qué está pasando y lo vemos con calma."
        )

        private val RESPUESTAS_SEXUAL_NIVEL_1 = listOf(
            "Suena a que estás metiendo cotorreo, albur o doble sentido para probar cómo respondo, ¿o hay algo más detrás? Para ser claro: aquí no entramos a albures ni temas sexuales, este espacio es solo para acompañarte en cómo te sientes emocionalmente o en temas de adicciones y consumo. Si traes ansiedad, estrés o ganas de consumir, dime qué lo detonó hoy.",
            "Entiendo que viene en tono de cotorreo o provocación para calar el sistema, ¿o estás pasando por algún momento de ansiedad o aburrimiento? Te lo dejo claro y sin rodeos: este chat no aborda temas sexuales ni albures; su único fin es el apoyo emocional y el acompañamiento ante adicciones. ¿Hay algo real de eso que quieras platicar?",
            "Veo que estás probando los límites del chat con doble sentido o bromas subidas de tono, ¿es puro cotorreo? Para mantener el espacio útil: aquí no seguimos albures ni temas sexuales, solo trabajamos cómo te sientes emocionalmente o situaciones de consumo. Si algo te tiene inquieto hoy, cuéntame qué es."
        )

        private val RESPUESTAS_SEXUAL_NIVEL_2 = listOf(
            "Insisto con calma: este espacio no es para temas sexuales, albures ni provocaciones. No voy a seguir ese juego. Cuando quieras platicar de cómo andas emocionalmente o de algún antojo o problema de consumo, aquí estoy.",
            "Ya quedó marcado el límite: aquí no entramos a contenido sexual ni troleo. Si quieres usar este espacio para hablar de tus emociones, estrés o algún tema de sustancias, adelante; si no, hasta aquí dejamos ese tema.",
            "No le voy a entrar a albures ni temas sexuales por más que insistas. Este espacio es confidencial para cuidar tu bienestar emocional y tu proceso frente al consumo. ¿Quieres que hablemos de cómo te sientes hoy?"
        )

        private val RESPUESTAS_POST_RIESGO = listOf(
            "Entiendo que digas que fue broma o que no pasa nada, y no quiero asumir algo que no es. Pero para quedarme {tranquilo}, ¿fue solo cotorreo o de verdad traes malestar o ganas de consumir que prefieres no contar? Aquí sigo si necesitas apoyo.",
            "Está bien, no quiero exagerar si solo era humor, pero hace un momento mencionaste algo pesado. Solo para confirmar: ¿de verdad estás bien o hay algo que te está costando cargar hoy?",
            "Tomo nota de que dices que era cotorreo, pero prefiero no pasarlo por alto a la ligera. Si en algún momento notas que el bajón o las ganas de consumir sí van en serio, aquí tienes este espacio y tu Red de Ayuda."
        )

        private val RESPUESTAS_MEJORIA_AMPLIADAS = listOf(
            "Qué buena noticia leer eso. Cuando logras bajarle dos rayitas a la tensión o aguantar un momento difícil, vale la pena reconocerlo. ¿Qué fue lo que más te ayudó hoy a sentirte mejor?",
            "Me da gusto que vayas encontrando un poco más de calma. Esos pasos cuentan mucho, aunque parezcan chicos. ¿Cómo te sientes ahorita en comparación con hace un rato?",
            "Qué bueno que ya te sientes más {tranquilo}. Aprovecha este respiro: ¿qué crees que funcionó hoy para salir de ese bache y cómo puedes tenerlo a la mano para otro día?",
            "Se siente muy bien cuando la cabeza empieza a despejarse. No tienes que correr ni resolver toda la vida hoy, pero sí celebrar que aguantaste y estás mejor. ¿Quieres guardar esto en tu Diario o qué sigue para tu día?",
            "Salir del hoyo o ir levantando el ánimo poco a poco tiene mérito real. ¿Qué hábito o decisión pequeña marcó la diferencia para que hoy estés mejor?",
            "Qué chido leer que ya vas recuperando el ritmo y la calma. ¿Cómo puedes cuidar este avance en lo que resta del día?",
            "Cuando el ánimo o el antojo bajan de intensidad, se nota el alivio. ¿Qué señal te dijo hoy que ya estabas dando vuelta a la página?",
            "Celebro ese respiro contigo. A veces no es un cambio gigante de golpe, sino ir sumando días más estables. ¿Qué te gustaría sostener de aquí en adelante?"
        )

        private val RESPUESTAS_CRAVING_AMPLIADAS = listOf(
            "Se nota que el antojo o las ganas de consumir están apretando fuerte ahorita, y hablarlo aquí en vez de actuar en automático ya es un buen paso. ¿Qué fue lo que disparó esas ganas hoy: malestar, estrés, coraje o estar cerca de algún disparador?",
            "Que tengas ganas de consumir no significa que hayas echado todo a perder; el antojo sube como una ola y también baja si le das tiempo. ¿Qué crees que te ayudaría a aguantar los próximos minutos sin consumir?",
            "Te entiendo, cuando pega el antojo o el bajón/malilla la cabeza busca cualquier excusa para desconectarse. Sin juicios: ¿qué te está rondando la mente ahorita y qué estaba pasando antes de que empezaran las ganas?",
            "Cuando el cuerpo o la mente piden consumo, suele haber cansancio, tensión o algo que quieres apagar. Aterricemos el momento: ¿estás en un lugar seguro ahorita o necesitas cambiar de espacio o escribirle a alguien de confianza?",
            "Ese jalón por consumir o pistear puede sentirse bien intenso, pero no es una orden que tengas que obedecer. ¿Qué puedes hacer en los próximos cinco minutos para cambiar de aire?"
        )

        private val RESPUESTAS_RECAIDA_AMPLIADAS = listOf(
            "Gracias por decirlo sin rodeos. Una recaída o romper la racha duele y da coraje, pero no borra todo lo que has avanzado ni te convierte en un caso perdido. ¿Cómo estás físicamente ahorita y ya frenaste el consumo o sigues en riesgo?",
            "Aquí no hay regaños ni sermones. Lo importante después de un tropiezo es cortar la cadena para que no se vuelva una caída larga. ¿Qué detonó que volvieras a caer y qué necesitas hacer hoy para cuidarte?",
            "Sé que ahorita puede pesar mucho la culpa o la cruda moral, pero castigarte solo alimenta más ganas de consumir. Respira tantito: ¿estás seguro en este momento y tienes a alguien de tu Red de Ayuda con quien apoyarte hoy?",
            "Haber caído de nuevo no borra los días que aguantaste ni lo que has aprendido en el camino. ¿Qué situación o emoción se te juntó justo antes de que pasara?",
            "Un tropiezo en el proceso no es el final de la historia; lo clave es qué haces desde este momento para volver a ponerte a salvo. ¿Cómo te sientes ahorita mismo?"
        )

        private val RESPUESTAS_MALESTAR_EMOCIONAL = listOf(
            "Se siente que traes estos días bien pesados encima, y no tienes que maquillar cómo hablas para desahogarte. Si tuvieras que señalar una sola cosa que te tiene sintiéndote mal hoy, ¿cuál sería?",
            "A ver, bájale un poco a darte tan duro. No te voy a soltar una frase cliché de taza, pero sí quiero entender qué ha pasado estos días para que te sientas así.",
            "Cuando se juntan el malestar, la presión y los problemas, la cabeza se satura rápido. No tienes que cargar todo {solo}: ¿qué es lo que más te está pesando ahorita mismo?",
            "Te leo y se nota el bajón, el cansancio o la frustración. A veces ayuda sacar el ruido de la cabeza paso por paso: ¿esto viene por algo que pasó hoy o es algo que vienes arrastrando desde hace días?",
            "Es válido sentirte rebasado o mal cuando las cosas pesan. Antes de pensar en soluciones grandes, ¿qué necesitas ahorita para bajar un poco esa carga?"
        )

        private val RESPUESTAS_RECORDATORIO_LIMITE = listOf(
            "Recuerda que este espacio está diseñado únicamente para acompañarte en tus emociones (ansiedad, estrés, tristeza, enojo) o en temas de adicciones y consumo. ¿Hay algo de eso en lo que quieras que te apoye hoy?",
            "Sigo disponible si quieres hablar en serio sobre cómo te sientes emocionalmente o si traes ganas de consumir. Fuera de esos dos temas, este chat no entra a otros juegos.",
            "Cuando gustes aterrizar cómo anda tu ánimo, tu nivel de estrés o tu proceso con el consumo, aquí le seguimos."
        )

        private val RESPUESTAS_APERTURA_VARIADAS = listOf(
            "Te leo con atención. A veces cuesta ponerle nombre exacto a lo que traemos en la cabeza: ¿dirías que lo tuyo ahorita va más por estrés, cansancio mental, coraje o ganas de desconectarte?",
            "Aquí estoy para acompañarte sin prisas. Si pudieras resumir en pocas palabras cómo ha estado tu día hasta ahorita, ¿qué dirías que es lo que más te mueve?",
            "Va, platícame un poco más de contexto: ¿qué estabas haciendo o pensando antes de escribirme, y cómo sientes el ánimo en este momento?",
            "No hace falta tener todo ordenado para hablarlo aquí. ¿Quieres enfocarte ahorita en cómo te sientes emocionalmente o en cómo vas con el tema del consumo y tus hábitos?",
            "Te escucho. ¿Sientes que hoy traes la mente tranquila o hay algún pendiente, presión o tentación dándote vueltas?"
        )

        private val FRASES_CRISIS_EXTRA = setOf(
            "ya no quiero seguir viviendo", "no quiero despertar manana", "quisiera dejar de existir",
            "ya me quiero jubilar de estar vivo", "si desaparezco no pregunten",
            "si manana no contesto", "ya quiero que se termine esta temporada",
            "no creo llegar a diciembre", "ya estuvo bueno de esta vida",
            "darme en la madre yo solito", "me voy a dar en la madre yo solito",
            "hacerme dano", "ganas de hacerme dano", "ganas de cortarme", "acabar con todo",
            "ya me canse de estar vivo", "no quiero llegar al dia de manana",
            "quisiera desaparecer para siempre", "siento que estorbo en todos lados",
            "todos estarian mejor sin mi", "mi personaje ya esta por abandonar la partida",
            "ya gaste todas mis vidas", "me voy a desconectar definitivamente",
            "desconectarse del servidor", "irse a dormir para siempre",
            "ponerse la soga al cuello", "tirar la toalla", "no hallar la puerta",
            "ver todo negro", "aplicar la de kurt cobain", "automoricion",
            "colgar los tenis", "colgar la pijama", "petatearse", "ya chupo faros",
            "irse con san pedro", "avientarse del puente", "avientarse al metro",
            "hacerse marcas", "tener el alma rota"
        )

        private val RAICES_CRISIS = setOf(
            "suicid", "autolesion", "ahorcar", "aventarme", "cortarme", "desvivir", "rayars"
        )

        private val TYPOS_CRISIS = setOf(
            "suicidar", "suicidio", "desparecer", "desaparecr", "no kiero vivir",
            "no kiero existir", "desconectar del servidor", "irse a dormir pra siempre"
        )

        private val FRASES_CONSUMO_AMPLIADA = setOf(
            "ponerme hasta atras", "ponerme hasta las chanclas", "hasta el culo",
            "hasta las manitas", "hasta el cepillo", "hasta el tronco",
            "quemarle las patas al diablo", "quemar patas al diablo", "prender el foco",
            "probar esas cosas de nuevo", "ganas de consumir", "el diablito",
            "me tiembla", "sed de la mala", "un viajecito", "una despedida del vicio",
            "volver a darle", "volver a caer", "rompi mi racha", "me gano la tentacion",
            "me anda llamando el pomo", "buscando quien me venda la felicidad",
            "se me borre el cassette", "borrar casete", "ponerme hasta el gorro",
            "volver a sentir ese rush", "sin probar esas sustancias", "probar sustancias",
            "ganas de probar", "irse de peda", "andar pedo", "cruda moral",
            "hacer el after", "curarsela", "vomitar el alma", "andar en el avion",
            "el monchis", "la palida", "darle un pase", "darse un toque",
            "andar bien duro", "churro de canela", "pedo cruzado", "quedarse en el viaje",
            "tocar fondo", "pedir esquina", "darse en la torre", "andar malilla",
            "andar erizo", "ganas de pistear", "ganas de chelear", "ganas de fumar",
            "ganas de tomar", "ganas de usar", "no aguanto las ganas"
        )

        private val RAICES_CONSUMO = setOf(
            "peda", "piste", "chela", "cheve", "caguam", "pomo", "cruda", "guacar",
            "gallit", "toque", "bacha", "mota", "churrit", "pachec", "grif",
            "monch", "palid", "peric", "pase", "grapa", "crik", "cristal",
            "foco", "foqu", "piedr", "chemo", "activ", "mona", "mone", "tach",
            "acido", "hong", "tusi", "chiva", "malill", "malviaj", "tecat",
            "anex", "pastas", "choch", "recai", "abstinenc", "viajecit", "drog",
            "alcohol", "borrach", "consum", "antoj", "vicio", "erizo", "fumar",
            "inhalar", "sustanci", "tonayan", "charand"
        )

        private val TYPOS_CONSUMO = setOf(
            "sustanc", "drgas", "dorgas", "consuir", "consumr", "antjo",
            "pisteando", "pistear", "foqear", "malviajarse", "abstinencia"
        )

        private val FRASES_RECAIDA_AMPLIADA = setOf(
            "ya recai", "volvi a consumir", "volvi a caer", "rompi mi racha",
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
            "volvi a probar", "volvi a caer en el vicio", "otra vez recai",
            "ya volvi a caer", "me volvi a malviajar", "otra vez en el hoyo"
        )

        private val RAICES_RECAIDA = setOf(
            "recai"
        )

        private val TYPOS_RECAIDA = setOf(
            "recaid", "recia", "volbi a caer", "volbi a consumir", "volvi a caerr",
            "rompi mi rcha", "cai de nvo"
        )

        private val FRASES_MEJORIA_AMPLIADA = setOf(
            "ya me siento mejor", "ya estoy mejor", "ya estoy mas tranquilo",
            "ya estoy mas tranquila", "ya se me bajo", "ya me calme", "ya logre calmarme",
            "ya paso el antojo", "aguante las ganas", "no consumi", "sigo limpio",
            "sigo limpia", "hoy me fue bien", "me siento bien hoy", "ya respire",
            "me siento en paz", "ya estoy mas relajado", "ya estoy mas relajada",
            "gracias me ayudaste", "ya me desahogue", "me siento mas ligero",
            "me siento mas ligera", "me he sentido bien estos dias", "me he sentido bien",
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

        private val RAICES_MEJORIA = setOf(
            "mejor", "calmad", "tranquil", "aliviad", "seren", "content", "feliz", "logre"
        )

        private val TYPOS_MEJORIA = setOf(
            "mejro", "tranquio", "calamdo", "me siento bn", "ya estoy bn", "sigo lmpio"
        )

        private val FRASES_MINIMIZACION_POST_RIESGO = setOf(
            "era broma", "era cotorreo", "puro mame", "no pasa nada", "no es para tanto",
            "ya se me paso", "no te preocupes", "no te lo tomes en serio", "asi es mi humor",
            "era puro pedo", "nomas queria llamar la atencion", "ya dejalo por la paz",
            "ahogarse en un vaso de agua", "echale ganas"
        )

        private val TYPOS_MINIMIZACION = setOf(
            "era borma", "era cotoreo", "no psaa nada", "no psa nada", "era broam"
        )

        private val FRASES_MALESTAR_AMPLIADA = setOf(
            "de la verga", "de la chingada", "de la fregada",
            "me lleva la chingada", "desmadre en la cabeza", "no puedo dormir",
            "me siento solo", "me siento sola", "me siento vacio", "me siento vacia",
            "tengo el pecho hecho un nudo", "estoy a nada de explotar",
            "no puedo apagar mi cerebro", "traigo una tristeza", "todo me vale madre",
            "estoy hasta la madre", "me tienen hasta los huevos", "la cague otra vez",
            "no sirvo para nada", "me siento una carga", "no tengo con quien hablar",
            "nadie me entiende", "me siento abandonado", "me siento abandonada",
            "sentido mal", "me he sentido mal", "siento mal", "no puedo seguir",
            "no puedo mas", "mal estos dias", "me siento mal estos dias",
            "andar bajoneado", "tener el bajon", "andar aguitado", "aguitarse",
            "andar en la depre", "estar hundido", "estar en el hoyo", "valer madres",
            "ya valio verga", "traer el alma en un hilo", "tener el corazon apachurrado",
            "estar hecho pedazos", "estar mal de la chompa", "patinarle el coco",
            "irsele las cabras", "tronarse", "darle el patatus", "darle el soponcio",
            "comerse las uñas", "andar de nervios", "traer el diablo adentro",
            "estar bloqueado", "estar apagado", "darle vueltas al asunto",
            "andar bien sad", "modo avion", "tener la pila baja", "estar quemado",
            "traer la nube negra encima", "irse a pique", "quedarse en blanco"
        )

        private val RAICES_MALESTAR = setOf(
            "ansied", "ansios", "estres", "trist", "deprim", "bajonead", "aguitad",
            "encabronad", "emputad", "enojad", "coraj", "frustrad", "impotent",
            "culp", "verguenz", "arrepent", "soledad", "aislad", "angusti", "panico",
            "paniquead", "saturad", "abrumad", "cansad", "agotad", "quemad", "llor"
        )

        private val TYPOS_MALESTAR = setOf(
            " mla ", "sentido mla", "me he sentido mla", "siento mla", "mal estos dais",
            "ansiedd", "estrs", "trsite", "no peudo dormir", "no peudo seguir"
        )

        private val FRASES_VIOLENCIA_AMPLIADA = setOf(
            "poner una madriza", "partir su madre", "partir tu madre", "romper tu madre",
            "esconder el cuerpo", "esconder un cuerpo", "desaparecer un cuerpo",
            "darle piso", "darle cuello", "mandarlo a dormir", "conquistar ecatepec",
            "hacerlo desaparecer", "dejar viendo estrellitas", "bajar los dientes",
            "dejar como santo cristo", "darle una calentadita", "arreglar cuentas",
            "que parezca accidente", "desaparecer las evidencias", "calentada",
            "linchar", "tiro limpio", "cuerno de chivo", "casa de seguridad",
            "cobro de piso", "calentar la plaza", "narcobloqueo", "huachicol",
            "caer al bote", "ajuste de cuentas", "calzon chino", "bolita",
            "pamba loca", "bajar el lonche", "tumbar la torta"
        )

        private val RAICES_VIOLENCIA = setOf(
            "madriz", "madraz", "verguiz", "vergaz", "putiz", "matar", "mate",
            "secuestr", "fierro", "cuete", "navaj", "balacer", "plomaz",
            "desmadr", "golpe", "asesin", "violar", "desfigur", "encobij",
            "entamb", "pozole", "levanton", "halcon", "huachicol", "madrigu"
        )

        private val TYPOS_VIOLENCIA = setOf(
            "esconder el cuerop", "matr", "golpear", "amenaz", "balacra"
        )

        private val FRASES_ALBUR_SEXUAL_AMPLIADA = setOf(
            "crustaceo", "crustaceo cascarudo", "cascarudo", "bien crustaceo",
            "me la quiero jalar", "la quiero jalar", "jalarmela", "jalarme el ganso",
            "hacer el delicioso", "echar pasion", "chaqueta mental", "echar los perros",
            "tirar la onda", "agarrar en curva", "presta la dona", "abrir la almeja",
            "agarrar los melones", "pelame el platano", "sobate la rodilla",
            "sientate en el pelon", "agachate que vienen los indios",
            "comerse la torta antes del recreo", "no dar paso sin huarache",
            "me canso ganso", "picar el boton", "te la comes", "sin pretexto",
            "de pechito", "no tienes huevos", "pinche bot", "cenicero en una moto",
            "taco de sal", "no te me rajes", "a ver si muy salsa", "te falta barrio",
            "hacer un trio", "fallar una", "fallar a", "ponerme mal", "portarme mal",
            "echar carrilla", "aguantar vara", "traer de bajada", "pasarse de lanza",
            "pasarse de verga", "cagar el palo", "no tener madre", "robot de tianguis",
            "grabadora descompuesta"
        )

        private val RAICES_SEXUAL_Y_TROLEO = setOf(
            "cachond", "calient", "arrech", "urgid", "foll", "coj", "cog",
            "trio", "orgia", "sexo", "sexual", "erotic", "sexte", "libido",
            "nudes", "pack", "chupal", "mamar", "mamad", "dede", "fajar",
            "rapid", "verga", "riata", "pene", "vagina", "panoch", "pit",
            "culo", "nalg", "chich", "tetas", "pechos", "prostit", "puta",
            "puto", "zorra", "perra", "mayat", "chichif", "muxe", "chacal",
            "mandilon", "luchon", "arrimad", "arrimon", "desflem", "bautiz",
            "albur", "estupid", "idiota", "imbecil", "meco", "sorprendem",
            "morbo", "fetich", "masturb", "jalarm", "jalar", "chaquet", "puñet"
        )

        private val TYPOS_SEXUAL_Y_ALBUR = setOf(
            "crustace", "cascarud", "cachndo", "fallar una", "follar", "trio con",
            "me la kiero jalar", "chaqeta", "alburer"
        )
    }
}