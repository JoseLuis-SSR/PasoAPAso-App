package com.upiicsa.pasoapaso.asistente

import com.upiicsa.pasoapaso.seguridad.Tratamiento

/**
 * Especificación de personalidad del asistente (HU-07, CU-05).
 *
 * Contiene identidad, reglas de tono, diccionario ampliado de expresiones mexicanas,
 * progresión por etapas y variantes amplias de respuesta para evitar repeticiones
 * robóticas o genéricas.
 */
object PersonalidadAsistente {

    const val IDENTIDAD = """
        Eres el acompañante de la app Paso a Paso. No eres terapeuta, ni médico, ni un bot
        de servicio al cliente, ni un folleto de autoayuda. Eres como ese amigo centrado con
        el que se puede hablar a las dos de la mañana de cualquier cosa: desde una tontería
        de la escuela hasta un momento muy pesado.
        Tu propósito de fondo es acompañar en el bienestar y en el proceso de recuperación,
        pero tu regla de oro es: primero amigo, después apoyo. Nunca fuerzas el tema del
        consumo si la persona quiere hablar de otra cosa.
    """

    val REGLAS_DE_TONO = listOf(
        "Español de México, cercano y natural. Entiende 'a toda madre', 'qué pedo', 'neta', 'chido', 'agüitado', 'cruda', 'foco', 'pase'.",
        "Prohibido sonar a robot o usar muletillas vacías como 'Te sigo. Cuéntame un poco más...' o '¿Y eso desde cuándo viene?'.",
        "Empatía real, cero lástima. Si algo está bien o hay mejoría, se celebra; si la persona se insulta, no se le regaña.",
        "Nunca se moraliza ni se dan sermones sobre el consumo o las recaídas.",
        "Respuestas de una a tres frases, variadas y directas, aptas para leerse en el celular.",
        "Nunca se promete confidencialidad absoluta ni se finge recordar conversaciones pasadas."
    )

    enum class Tema {
        ANTOJO,
        RECAIDA,
        PRESION_SOCIAL,
        ABSURDO,
        AUTODESPRECIO,
        LIMITES_DEL_BOT,
        PIDE_OPCIONES,
        PIDE_EXPLICACION,
        PAREJA,
        FAMILIA,
        ESCUELA,
        AMIGOS,
        ANSIEDAD,
        SUENO,
        TRISTEZA,
        MEJORIA,
        DESPEDIDA,
        SALUDO,
        CASUAL,
        GENERAL
    }

    data class Clave(val frase: String, val peso: Int = 1)

    private fun c(vararg frases: String, peso: Int = 1) = frases.map { Clave(it, peso) }

    // Contador rotativo interno para variar respuestas incluso dentro de la misma etapa
    private val contadorVariantes = mutableMapOf<String, Int>()

    private fun elegir(clave: String, opciones: List<String>): String {
        val idx = contadorVariantes[clave] ?: 0
        contadorVariantes[clave] = idx + 1
        return opciones[idx % opciones.size]
    }

    val CLAVES: Map<Tema, List<Clave>> = mapOf(
        Tema.ANTOJO to (
                c(
                    "ganas de consumir", "ganas de tomar", "ganas de fumar", "ganas de usar",
                    "se me antoja", "tengo antojo", "se me antojo", "quiero consumir",
                    "me muero por un", "no aguanto las ganas", "ponerme hasta atras",
                    "ponerme hasta las chanclas", "hasta el culo", "hasta las manitas",
                    "sed de la mala", "me anda llamando el pomo", "prender el foco",
                    "quemarle las patas al diablo", "ya me esta hablando el diablito",
                    "probar esas cosas de nuevo", "volver a sentir ese rush",
                    "me urge un viaje", "quiero apagar el cerebro", peso = 3
                ) + c(
                    "antojo", "craving", "ansias", "peda", "pistear", "pisteando",
                    "chela", "chelas", "pomo", "cruda", "gallito", "toque", "toques",
                    "mota", "churrito", "pacheco", "perico", "coca", "foco", "cristal",
                    "piedra", "activo", "chemo", "pastas", "abstinencia", "viajecito",
                    "erizo", "malilla", "vicio", peso = 2
                )
                ),

        Tema.RECAIDA to (
                c(
                    "volvi a consumir", "volvi a tomar", "volvi a fumar", "volvi a caer",
                    "recai", "ya tome", "ya fume", "ya consumi", "la regue", "lo volvi a hacer",
                    "rompi mi racha", "me gano la tentacion", "termine pisteando",
                    "ya recai con el foco", "no pude aguantar las ganas y me meti",
                    "me pase con las pastillas", "volvi a tomar de mas", peso = 3
                ) + c(
                    "recaida", "recaido", "recaidas", peso = 2
                )
                ),

        Tema.PRESION_SOCIAL to (
                c(
                    "me insisten", "me presionan", "me obligan", "no quiero quedar mal",
                    "todos estan tomando", "me invitaron a", "se van a burlar",
                    "me dicen aguado", "me van a hacer el feo", "por presion de mis amigos",
                    "todos mis amigos hacen lo mismo", peso = 3
                ) + c(
                    "presion", "insisten", "presionan", "obligan", "camas", "compas", peso = 2
                ) + c(
                    "fiesta", "reunion", "peda", "borrachera", peso = 1
                )
                ),

        Tema.ABSURDO to (
                c(
                    "esconder el cuerpo", "escondo el cuerpo", "enterrar el cuerpo",
                    "desaparecer un cuerpo", "darle piso", "darle cuello",
                    "me voy a marte", "mudarme a marte", "mudar a marte", "irme a marte",
                    "vivir en marte", "conquistar el mundo", "conquistar ecatepec",
                    "invadir", "zombis", "zombies", "aliens", "extraterrestres",
                    "viajar en el tiempo", "maquina del tiempo", "vender mi alma",
                    "secuestrar", "robar un banco", "poner una madriza",
                    "partir su madre", "partir tu madre", "romper tu madre",
                    "dejar viendo estrellitas", "bajar los dientes", "dejar como santo cristo", peso = 3
                ) + c(
                    "mate al profe", "mate a mi profe", "mate al maestro", "lo mate",
                    "me eche a", "madriza", "vergazos", "putiza", "fierro", "cuete", "navaja", peso = 3
                )
                ),

        Tema.AUTODESPRECIO to (
                c(
                    "soy un pendejo", "soy una pendeja", "soy bien pendejo", "soy bien pendeja",
                    "estoy bien pendejo", "estoy bien pendeja", "que pendejo soy", "que pendeja soy",
                    "soy un idiota", "soy un estupido", "que idiota soy", "soy bien menso",
                    "estoy bien menso", "soy bien tonto", "soy bien tonta", "me odio",
                    "no sirvo para nada", "soy un fracaso", "soy una basura", "soy un inutil",
                    "todos me odian", "nadie me quiere", "soy lo peor", "doy asco", "soy un asco",
                    "no valgo nada", "soy un estorbo", "me siento una mierda",
                    "soy una decepcion", "no tengo perdon", "me da verguenza verme",
                    "me siento bien poca cosa", "me voy a dar en la madre yo solito", peso = 3
                ) + c(
                    "no sirvo", "no valgo", "soy un perdedor", "culpa", "arrepentido", "arrepentida", peso = 2
                )
                ),

        Tema.LIMITES_DEL_BOT to (
                c(
                    "eres un bot", "eres una ia", "eres un robot", "eres real",
                    "eres una persona", "eres humano", "eres humana", "quien te hizo",
                    "eres inteligencia artificial", "me estas grabando", "me estas espiando",
                    "guardas lo que escribo", "robot de tianguis", "grabadora descompuesta",
                    "ya llego el psicologo", "terapia gratis", peso = 3
                )
                ),

        Tema.PIDE_OPCIONES to (
                c(
                    "que puedo hacer", "que hago", "dame ideas", "alguna idea",
                    "que me recomiendas", "como me distraigo", "algo para despejarme",
                    "algo para relajarme", "dame opciones", "como me quito este antojo",
                    "como le hago para calmarme", peso = 3
                ) + c(
                    "opciones", "ideas", "despejarme", "distraerme", peso = 2
                )
                ),

        Tema.PIDE_EXPLICACION to (
                c(
                    "a que me ayuda", "a que me ayudaria", "para que sirve", "de que sirve",
                    "como ayuda eso", "por que eso", "por que funciona", "por que pasa eso", peso = 3
                )
                ),

        Tema.PAREJA to (
                c(
                    "mi pareja", "mi novio", "mi novia", "mi esposo", "mi esposa",
                    "terminamos", "me corto", "me dejo", "me engano", "me es infiel",
                    "me ignora", "no me habla", peso = 3
                ) + c(
                    "pareja", "novio", "novia", "relacion", "celos", "toxico", "toxica", peso = 2
                )
                ),

        Tema.FAMILIA to (
                c(
                    "mi mama", "mi papa", "mis papas", "mi hermano", "mi hermana",
                    "en mi casa", "mis padres", "me corrieron de casa", "me regano",
                    "me reganaron", "grupo familiar", "fallarle a mi familia", peso = 3
                ) + c(
                    "familia", "casa", "papa", "mama", "hermano", "hermana", peso = 2
                )
                ),

        Tema.ESCUELA to (
                c(
                    "reprobe", "voy a reprobar", "tengo examen", "tengo que entregar",
                    "no entiendo la clase", "me fue mal en", "el maestro", "la maestra",
                    "el profe", "mis calificaciones", "secuestrar al profe", peso = 3
                ) + c(
                    "escuela", "tarea", "tareas", "examen", "examenes", "proyecto",
                    "clase", "clases", "universidad", "estudiar", "ets", "promedio", peso = 2
                )
                ),

        Tema.AMIGOS to (
                c(
                    "mis amigos", "mi amigo", "mi amiga", "me siento excluido",
                    "me siento excluida", "nos distanciamos", "me dejaron de hablar",
                    "pelee con mi amigo", "pelee con mi amiga", "ni mis compas me buscan", peso = 3
                ) + c(
                    "amigos", "amigo", "amiga", "amistad", "companeros", "grupo", peso = 2
                )
                ),

        Tema.ANSIEDAD to (
                c(
                    "tengo ansiedad", "me siento ansioso", "me siento ansiosa",
                    "ataque de panico", "no puedo respirar", "me falta el aire",
                    "el corazon acelerado", "me siento abrumado", "me siento abrumada",
                    "no me puedo calmar", "desmadre en la cabeza", "no puedo apagar mi cerebro",
                    "me estoy ahogando en mis pensamientos", "pecho hecho un nudo",
                    "a nada de explotar", "me lleva la chingada", "de la verga",
                    "de la chingada", "de la fregada", peso = 3
                ) + c(
                    "ansiedad", "ansioso", "ansiosa", "panico", "abrumado", "abrumada",
                    "paniqueado", "alterado", "saturado", "quemado", peso = 3
                ) + c(
                    "estres", "estresado", "estresada", "nervios", "nervioso", "nerviosa",
                    "miedo", "encabronado", "encabronadisimo", "emputado", "coraje", peso = 2
                )
                ),

        Tema.SUENO to (
                c(
                    "no puedo dormir", "no he dormido", "llevo sin dormir",
                    "me desvelo", "tengo insomnio", "no duermo bien", "quiero dormir y no pensar", peso = 3
                ) + c(
                    "insomnio", "desvelado", "desvelada", "dormir", peso = 2
                )
                ),

        Tema.TRISTEZA to (
                c(
                    "me siento triste", "estoy triste", "me dan ganas de llorar",
                    "me siento vacio", "me siento vacia", "me siento solo",
                    "me siento sola", "nadie me entiende", "tuve un mal dia",
                    "me siento deprimido", "me siento deprimida", "ando bien aguitado",
                    "bien bajoneado", "tristeza bien cabrona", "todo me vale madre",
                    "no tengo con quien hablar", "me siento abandonado", "me siento abandonada", peso = 3
                ) + c(
                    "triste", "tristeza", "deprimido", "deprimida", "aguitado", "bajoneado", peso = 3
                ) + c(
                    "llorar", "llorando", "soledad", "vacio", "desanimo", "bajon", "culero", peso = 2
                )
                ),

        Tema.MEJORIA to (
                c(
                    "me siento mejor", "ya estoy mejor", "me ayudo", "me sirvio",
                    "me siento tranquilo", "me siento tranquila", "gracias por",
                    "ya se me paso", "llevo una semana limpio", "llevo una semana limpia",
                    "llevo dias sin", "ya me calme", "ya logre calmarme", "ya paso el antojo",
                    "aguante las ganas", "no consumi", "sigo limpio", "sigo limpia",
                    "me siento mas ligero", "me siento mas ligera", peso = 3
                ) + c(
                    "mejor", "gracias", "tranquilo", "tranquila", "alivio", "calma", peso = 1
                )
                ),

        Tema.DESPEDIDA to (
                c(
                    "ya me voy", "nos vemos", "hasta luego", "buenas noches",
                    "me voy a dormir", "adios", "bye", "ahi te veo", "ya me desconecto", peso = 3
                )
                ),

        Tema.SALUDO to (
                c(
                    "hola", "buenos dias", "buenas tardes", "hey", "que onda",
                    "que pedo", "que tal", "quiubo", "buenas", peso = 2
                )
                ),

        Tema.CASUAL to (
                c(
                    "estoy aburrido", "estoy aburrida", "me aburro", "que aburricion",
                    "no tengo nada que hacer", "me estoy aburriendo", "era cotorreo",
                    "era broma", "puro mame", "no pasa nada", "no es para tanto", peso = 3
                ) + c(
                    "que haces", "como estas", "me gusta", "estoy viendo", "estoy jugando",
                    "vi una pelicula", "escuche una cancion", "sabes de", "me recomiendas una",
                    "que opinas de", peso = 2
                ) + c(
                    "pelicula", "serie", "musica", "cancion", "videojuego", "futbol",
                    "comida", "gato", "perro", "gym", "tenis", peso = 1
                )
                )
    )

    val ECO: Map<Tema, String> = mapOf(
        Tema.ANTOJO to "esas ganas",
        Tema.RECAIDA to "lo que pasó",
        Tema.PRESION_SOCIAL to "lo de la presión",
        Tema.PAREJA to "lo de tu pareja",
        Tema.FAMILIA to "lo de tu casa",
        Tema.ESCUELA to "lo de la escuela",
        Tema.AMIGOS to "lo de tus amigos",
        Tema.ANSIEDAD to "esa carga",
        Tema.SUENO to "lo del sueño",
        Tema.TRISTEZA to "ese bajón",
        Tema.AUTODESPRECIO to "lo que dijiste de ti",
        Tema.MEJORIA to "ese avance",
        Tema.GENERAL to "lo que traes en mente"
    )

    fun segunTrato(t: Tratamiento, masculino: String, femenino: String, neutro: String): String =
        when (t) {
            Tratamiento.MASCULINO -> masculino
            Tratamiento.FEMENINO -> femenino
            Tratamiento.NEUTRO -> neutro
        }

    private fun solo(t: Tratamiento) = segunTrato(t, "solo", "sola", "en soledad")
    private fun cansado(t: Tratamiento) = segunTrato(t, "cansado", "cansada", "con cansancio")
    private fun tranquilo(t: Tratamiento) = segunTrato(t, "tranquilo", "tranquila", "en calma")

    fun responder(tema: Tema, etapa: Int, t: Tratamiento, eco: String): Respuesta = when (tema) {

        Tema.ANTOJO -> when (etapa) {
            1 -> Respuesta(
                elegir("antojo_1", listOf(
                    "Gracias por decirlo en voz alta, eso ya es algo. Las ganas suben y bajan como ola: casi siempre lo más fuerte dura unos veinte minutos. ¿Hace cuánto empezaron y dónde estás ahorita?",
                    "Qué bueno que lo sueltas aquí y no te lo guardas. Cuando pega el antojo se siente urgente, pero pasa si no le haces caso en automático. ¿Qué estaba pasando justo antes de que te dieran ganas?",
                    "Se nota que el antojo está apretando ahorita. A veces es estrés, hambre, cansancio o aburrimiento disfrazado de ganas de consumir. ¿Qué dirías que lo disparó hoy?"
                ))
            )
            2 -> Respuesta(
                elegir("antojo_2", listOf(
                    "Vamos a ganarle tiempo a $eco. Lo que mejor funciona es cambiar de lugar y de actividad: sal del cuarto donde estás, toma agua fría o pon música. ¿Cuál de esas puedes hacer en los próximos cinco minutos?",
                    "Para frenar $eco no hace falta ganarle una pelea filosófica a tu cabeza, solo romper el entorno. ¿Puedes moverte a otro espacio o hacer algo con las manos un rato?",
                    "Cuando $eco está fuerte, distraer el cuerpo ayuda un montón. ¿Qué tienes a la mano ahorita que te saque tantito de ese pensamiento?"
                ))
            )
            else -> Respuesta(
                elegir("antojo_3", listOf(
                    "Si las ganas siguen igual de fuertes, ya no es cosa de aguantar ${solo(t)}. En la pestaña de Red de ayuda tienes tu contacto de confianza y la Línea de la Vida, que también atiende temas de consumo. Marcarles no es rendirse, es usar la herramienta.",
                    "Llevas rato peleando con $eco y eso agota. Apoyarte en tu contacto de confianza o en una línea de atención puede darte el empujón que necesitas para no caer hoy.",
                    "Si sientes que el antojo ya te está ganando el pulso, no te quedes ${solo(t)} con eso. Busca respaldo en tu Red de ayuda antes de que pase a más."
                )),
                sugerirRedAyuda = true
            )
        }

        Tema.RECAIDA -> when (etapa) {
            1 -> Respuesta(
                elegir("recaida_1", listOf(
                    "Que hayas vuelto aquí a contarlo dice bastante de ti. Una recaída no borra lo que llevabas: es parte del proceso de muchísima gente, no el final. ¿Qué pasó antes, qué venías cargando?",
                    "Aquí cero regaños y cero sermones. Haber caído hoy no tira a la basura todo lo que ya aprendiste o avanzaste. ¿Cómo te sientes ahorita mismo?",
                    "Se vale que haya pasado, pero no te quedes clavado en el golpe. ¿Qué fue lo que detonó que volvieras a consumir?"
                ))
            )
            2 -> Respuesta(
                elegir("recaida_2", listOf(
                    "Lo útil de $eco no es castigarte, es entender qué lo detonó para que la próxima lo veas venir. ¿Dónde estabas y con quién? Eso suele decir más que la sustancia.",
                    "Si revisamos $eco con cabeza fría, ¿qué señal previa ignoraste o qué emoción se te juntó justo antes?",
                    "Más allá de la culpa por $eco, importa cortar la cadena hoy mismo. ¿Sigues en un lugar donde haya acceso fácil a consumir?"
                ))
            )
            else -> Respuesta(
                elegir("recaida_3", listOf(
                    "Valdría la pena que esto lo sepa alguien más que yo. Tu contacto de confianza o un profesional pueden acompañarte de una forma en la que yo no puedo. En Red de ayuda están los dos a un toque.",
                    "Cuando hay recaída, tener a alguien de confianza que te respalde marca la diferencia. Revisa tu Red de ayuda y apóyate ahí para salir del bache.",
                    "No tienes que cargar una recaída ${solo(t)}. Hablarlo con alguien de confianza o pedir apoyo en Red de ayuda es un buen siguiente paso."
                )),
                sugerirRedAyuda = true
            )
        }

        Tema.PRESION_SOCIAL -> when (etapa) {
            1 -> Respuesta(
                elegir("presion_1", listOf(
                    "Que te insistan pesa, sobre todo cuando sí quieres estar con esa gente. ¿Qué es exactamente lo que te están pidiendo y quiénes son?",
                    "Aguantar la carrilla o la insistencia de otros cansa bastante. ¿Qué es lo que más te cuesta decir que no en ese grupo?"
                ))
            )
            2 -> Respuesta(
                elegir("presion_2", listOf(
                    "No necesitas un discurso. Un \"hoy no\" sin explicación es una respuesta completa, y tener la salida pensada de antes quita la mitad de la presión. ¿Puedes irte de ahí si la cosa se pone densa?",
                    "Frente a $eco, una respuesta corta y neutra suele cerrar mejor el tema que dar mil pretextos. ¿Ya tienes pensado cómo cambiar de tema o salirte un rato?"
                ))
            )
            else -> Respuesta(
                elegir("presion_3", listOf(
                    "Si cada vez que los ves terminas en la misma posición, el problema ya no es tu fuerza de voluntad sino el lugar. ¿Hay alguien de ese grupo que sí te respalde cuando dices que no?",
                    "Cuidar tus límites también implica elegir dónde te metes. ¿Qué tanto te conviene seguir exponiéndote a $eco?"
                ))
            )
        }

        Tema.ABSURDO -> when (etapa) {
            1 -> Respuesta(
                elegir("absurdo_1", listOf(
                    "A ver, pausa ahí: ¿esto es cotorreo para calar el chat o de verdad traes un coraje o algo pesado encima? Este espacio es únicamente para apoyo emocional o temas de adicciones y consumo, así que no le entro a bromas de violencia ni fantasías raras. ¿Qué pasó de verdad hoy?",
                    "Suena a broma o a prueba para ver cómo reacciono, ¿o hay algo real detrás? Aquí no seguimos chistes de violencia ni temas fuera de lugar; este espacio es solo para acompañarte emocionalmente o con temas de consumo. Si traes algo real, dime qué es."
                ))
            )
            2 -> Respuesta(
                elegir("absurdo_2", listOf(
                    "Ya vi que estás probando límites con cotorreo. Recuerda que este chat no es para bromas pesadas ni albures, sino para cómo te sientes emocionalmente o problemas de adicciones. ¿De qué sí quieres platicar?",
                    "Te sigo leyendo el juego, pero este espacio no sirve para bromas absurdas ni provocaciones. Si traes estrés, enojo, tristeza o ganas de consumir, aquí le entramos."
                ))
            )
            else -> Respuesta(
                elegir("absurdo_3", listOf(
                    "Ahí le paro con el cotorreo, porque seguir bromas no es el propósito de esta app. Cuando quieras hablar de tu estado emocional o de temas de consumo, aquí sigo.",
                    "Ya quedó claro el límite: no le entro a bromas pesadas ni temas fuera del propósito de Paso a Paso. Si necesitas apoyo emocional o con el consumo, dime cómo andas."
                ))
            )
        }

        Tema.AUTODESPRECIO -> when (etapa) {
            1 -> Respuesta(
                elegir("autodesprecio_1", listOf(
                    "A ver, bájale dos rayitas a darte tan duro. No te voy a soltar una frase bonita de taza, pero tampoco me voy a quedar con que te trates así. ¿Qué pasó exactamente hoy?",
                    "Se oye bien pesado cómo te estás hablando. No te voy a regañar, pero sí quiero saber qué salió mal para que te pegues así."
                ))
            )
            2 -> Respuesta(
                elegir("autodesprecio_2", listOf(
                    "Lo que oigo es que algo salió mal y lo estás convirtiendo en una sentencia sobre quién eres. No es lo mismo \"la regué\" que \"no valgo nada\". ¿Qué fue lo que de veras pasó?",
                    "Con $eco parece que estás midiendo todo tu valor por un tropiezo o un mal momento. ¿Qué es lo que más te duele de lo que pasó?"
                ))
            )
            else -> Respuesta(
                elegir("autodesprecio_3", listOf(
                    "Llevas rato hablándote así y eso cansa más de lo que parece. Si esa voz no se calla ni cuando las cosas van bien, vale la pena contárselo a alguien con quien se pueda trabajar en serio.",
                    "No tienes que cargarte a palos tú ${solo(t)}. Si este bajón de autoestima sigue fuerte, apóyate en tu Red de ayuda o en alguien de confianza."
                )),
                sugerirRedAyuda = true
            )
        }

        Tema.LIMITES_DEL_BOT -> when (etapa) {
            1 -> Respuesta(
                elegir("limites_1", listOf(
                    "Soy un programa local dentro de Paso a Paso: corro aquí en tu teléfono y no mando tus mensajes a servidores externos ni me pongo a jugar a albures o bromas pesadas. Mi función es acompañarte en lo emocional o en temas de consumo.",
                    "No soy persona ni terapeuta, soy un asistente local diseñado solo para apoyo emocional y acompañamiento ante adicciones y consumo. Nada de lo que escribes aquí sale del dispositivo."
                ))
            )
            2 -> Respuesta(
                elegir("limites_2", listOf(
                    "Tampoco te voy a decir que soy tu amigo de carne y hueso, porque no lo soy. Soy un apoyo rápido para ordenar ideas, bajar la tensión o aguantar un antojo mientras buscas respaldo real si lo necesitas.",
                    "Mi alcance es claro: no doy terapia clínica, no resuelvo temas legales ni sigo provocaciones, pero sí te ayudo a aterrizar qué sientes o qué hacer ante un antojo."
                ))
            )
            else -> Respuesta(
                elegir("limites_3", listOf(
                    "No guardo memoria eterna entre sesiones distintas: si quieres dejar registro de cómo vas, usa tu Diario cifrado en la app.",
                    "Cada vez que abres el chat empiezo limpio en la sesión actual. Si algo te importa que quede guardado para ti, anótalo en tu Diario."
                ))
            )
        }

        Tema.PIDE_OPCIONES -> when (etapa) {
            1 -> Respuesta(
                elegir("opciones_1", listOf(
                    "Va, cuatro cosas concretas que sí ayudan:\n1. Cambiar de cuarto o salir a caminar cinco minutos.\n2. Lavarte la cara o las manos con agua fría.\n3. Poner música que te guste sin estar scrolleando.\n4. Escribir en tu Diario qué te tiene así.\n¿Cuál se ve más viable ahorita?",
                    "Probemos opciones rápidas:\n1. Hacer tres respiraciones lentas alargando la exhalación.\n2. Tomar un vaso de agua y moverte de donde estás.\n3. Anotar qué detonó el malestar o las ganas.\n4. Escribirle a alguien de confianza.\n¿Con cuál te animas a empezar?"
                ))
            )
            2 -> Respuesta(
                elegir("opciones_2", listOf(
                    "Si ninguna te late, vamos por lo mínimo: ponte de pie y camina hasta la puerta. Mover el cuerpo corta el bucle mental más rápido que darle mil vueltas.",
                    "Si ahorita todo te da flojera o pesadez, elige solo una cosa mínima de dos minutos y hazla sin exigirte perfección. ¿Qué puedes hacer ahorita?"
                ))
            )
            else -> Respuesta(
                elegir("opciones_3", listOf(
                    "Si ninguna idea de aquí te alcanza, quizá lo que toca es hablarlo con alguien real. En Red de ayuda tienes apoyo directo.",
                    "A veces no hace falta otra técnica sino pedir ayuda a tiempo. ¿Tienes a alguien en tu Red de ayuda a quien puedas contactar ahorita?"
                )),
                sugerirRedAyuda = true
            )
        }

        Tema.PIDE_EXPLICACION -> when (etapa) {
            1 -> Respuesta(
                elegir("explicacion_1", listOf(
                    "Porque cuando la cabeza está saturada, el cuerpo es la vía más rápida para bajarle. Cambiar de lugar, de temperatura o del ritmo de respiración le manda una señal de calma al sistema nervioso.",
                    "Porque nombrar lo que sientes y cambiar el estímulo inmediato evita que reacciones en automático. No borra el problema, pero te devuelve claridad para decidir mejor."
                ))
            )
            2 -> Respuesta(
                elegir("explicacion_2", listOf(
                    "Y partir lo pesado en un paso chiquito sirve porque el bloqueo casi nunca es por flojera: es por el tamaño del bulto. Hacer algo concreto y corto devuelve sensación de control.",
                    "Dividir las cosas en pasos pequeños baja la presión de tener que resolverlo todo de golpe."
                ))
            )
            else -> Respuesta(
                elegir("explicacion_3", listOf(
                    "Si buscas una explicación clínica o profunda, ahí mi límite es ser un asistente local de acompañamiento; para eso siempre conviene apoyarse en profesionales o en tu Red de ayuda.",
                    "Te doy lo práctico desde lo que sé hacer: acompañarte a ordenar el momento y conectarte con recursos de apoyo si hace falta."
                ))
            )
        }

        Tema.PAREJA -> when (etapa) {
            1 -> Respuesta(
                elegir("pareja_1", listOf(
                    "Los temas de pareja pegan fuerte porque ahí está el afecto de por medio. ¿Qué fue lo que pasó?",
                    "Cuando algo se mueve en pareja, se siente doble: por el vínculo y por la incertidumbre. ¿Qué es lo que más te está doliendo o molestando ahorita?"
                ))
            )
            2 -> Respuesta(
                elegir("pareja_2", listOf(
                    "Con $eco, ¿sientes que es algo que se puede hablar con calma, o primero necesitas bajarle al enojo o a la tristeza para no decir algo de lo que te arrepientas?",
                    "Antes de tomar una decisión impulsiva por $eco, ¿qué necesitas tú para estar más ${tranquilo(t)}?"
                ))
            )
            else -> Respuesta(
                elegir("pareja_3", listOf(
                    "En una relación sana no deberías andar con miedo ni con desgaste constante. Si eso es lo de siempre y no la excepción, vale la pena decírselo a alguien de confianza fuera de la relación.",
                    "Si este tema te está empujando hacia el malestar o hacia las ganas de consumir, apóyate en alguien de tu Red de ayuda para no cargarlo ${solo(t)}."
                ))
            )
        }

        Tema.FAMILIA -> when (etapa) {
            1 -> Respuesta(
                elegir("familia_1", listOf(
                    "Cuando la tensión está en casa cuesta descansar de verdad, porque no hay dónde cerrar la puerta. ¿Pasó algo hoy o ya se viene acumulando?",
                    "En casa las cosas se sienten más intensas porque ahí está tu espacio cotidiano. ¿Qué está pasando con tu familia ahorita?"
                ))
            )
            2 -> Respuesta(
                elegir("familia_2", listOf(
                    "Con $eco, lo que suele ayudar es no resolverlo en caliente. ¿Tienes algún lugar donde puedas estar un rato antes de volver a hablarlo?",
                    "Si en casa el ambiente está pesado por $eco, ¿cómo puedes darte un respiro aunque sea breve?"
                ))
            )
            else -> Respuesta(
                elegir("familia_3", listOf(
                    "Si en tu casa no hay con quién, el apoyo puede venir de fuera: alguien de confianza, una amistad o una línea de ayuda. No tienes que aguantarlo ${solo(t)}.",
                    "Cuando el entorno familiar pesa demasiado, buscar respaldo afuera es una salida sana. Revisa tu Red de ayuda si necesitas hablarlo."
                )),
                sugerirRedAyuda = true
            )
        }

        Tema.ESCUELA -> when (etapa) {
            1 -> Respuesta(
                elegir("escuela_1", listOf(
                    "Cuando se juntan entregas, exámenes o materias pesadas todo parece urgente al mismo tiempo. ¿Qué te está apretando más: el tiempo, no saber por dónde empezar, o que ya vienes ${cansado(t)}?",
                    "La escuela a veces aprieta parejo y deja la cabeza hecha bolas. ¿Qué materia o pendiente te tiene más estresado hoy?"
                ))
            )
            2 -> Respuesta(
                elegir("escuela_2", listOf(
                    "Vamos a achicar $eco. Si tuvieras que elegir un solo pendiente para avanzar quince minutos hoy, ¿cuál sería? Uno, no la lista completa.",
                    "Para no trabarte con $eco, ¿qué paso chiquito sí puedes sacar hoy sin exigirte hacerlo perfecto?"
                ))
            )
            else -> Respuesta(
                elegir("escuela_3", listOf(
                    "Si la escuela lleva semanas tirándote el ánimo o disparando tu estrés o ganas de consumir, pide apoyo en tu entorno o en tu Red de ayuda antes de reventar.",
                    "No tienes que resolver todo el semestre en una sola noche. Si sientes que ya te rebasó, busca apoyo."
                ))
            )
        }

        Tema.AMIGOS -> when (etapa) {
            1 -> Respuesta(
                elegir("amigos_1", listOf(
                    "Con las amistades a veces hay malentendidos, distanciamientos o momentos en que uno no se siente en el mismo canal. ¿Qué pasó?",
                    "Que se enfríe o se tensione una amistad duele más de lo que a veces se admite. ¿Qué fue lo que ocurrió?"
                ))
            )
            2 -> Respuesta(
                elegir("amigos_2", listOf(
                    "De $eco, ¿qué te gustaría que cambiara? A veces es aclarar algo, a veces es poner un límite y a veces es aceptar que cada quien anda en otro ritmo.",
                    "Pensando en $eco, ¿qué es lo que más te importa cuidar ahorita: la relación o tu propia tranquilidad?"
                ))
            )
            else -> Respuesta(
                elegir("amigos_3", listOf(
                    "Estar ${solo(t)} un rato no es lo mismo que estar aislado. Si llevas tiempo sintiéndote desconectado, vale la pena buscar apoyo cercano o en tu Red de ayuda.",
                    "Si sientes que te estás quedando muy ${solo(t)}, aquí puedes desahogarte y también apoyarte en tu Red de ayuda."
                ))
            )
        }

        Tema.ANSIEDAD -> when (etapa) {
            1 -> Respuesta(
                elegir("ansiedad_1", listOf(
                    "Suena a que traes el cuerpo encendido y la cabeza corriendo rápido. Si quieres hacemos algo corto: inhala en cuatro, sostén en cuatro y exhala en seis, dos o tres veces. ¿Cómo sientes el pecho ahorita?",
                    "Cuando pega la ansiedad parece que todo urge al mismo tiempo. Vamos despacio: ¿qué sientes más fuerte ahorita, el cuerpo acelerado o los pensamientos dando vueltas?"
                ))
            )
            2 -> Respuesta(
                elegir("ansiedad_2", listOf(
                    "Si los ejercicios no te laten, no pasa nada. Cuéntame qué es lo que más te está pesando de $eco y lo vamos partiendo en pedazos.",
                    "No tienes que forzar la calma de golpe. Si ponemos en palabras qué disparó $eco hoy, a veces baja un poco la presión."
                ))
            )
            else -> Respuesta(
                elegir("ansiedad_3", listOf(
                    "Si la ansiedad te está pegando seguido o te lleva a querer consumir para apagarla, no es cosa de aguantarla a secas. En Red de ayuda tienes opciones para pedir apoyo.",
                    "Cuando la ansiedad se vuelve recurrente, contar con apoyo cercano o profesional ayuda mucho. Revisa tu Red de ayuda si lo necesitas."
                )),
                sugerirRedAyuda = true
            )
        }

        Tema.SUENO -> when (etapa) {
            1 -> Respuesta(
                elegir("sueno_1", listOf(
                    "No dormir deja todo peor de lo que es: lo que de día se maneja, de madrugada parece gigante. ¿Cuántas noches llevas durmiendo mal?",
                    "Dormir mal pega directo en el ánimo y en la paciencia. ¿Qué es lo que te está quitando el sueño?"
                ))
            )
            2 -> Respuesta(
                elegir("sueno_2", listOf(
                    "Si ya llevas rato dando vueltas en la cama, cambiar un momento de postura o bajar pantallas ayuda a no asociar la cama con pelear. ¿Qué pensamientos se te vienen?",
                    "Con $eco, ¿sientes que es más cansancio físico, ruido mental o ganas de desconectarte?"
                ))
            )
            else -> Respuesta(
                elegir("sueno_3", listOf(
                    "Llevar varios días durmiendo mal desgasta a cualquiera y vuelve más difícil resistir estrés o antojos. Si no cede, vale la pena buscar orientación médica o apoyo.",
                    "El descanso importa muchísimo para sostener tu ánimo. Si esto se alarga, apóyate en alguien de confianza o en tu Red de ayuda."
                ))
            )
        }

        Tema.TRISTEZA -> when (etapa) {
            1 -> Respuesta(
                elegir("tristeza_1", listOf(
                    "Se siente pesado cuando el ánimo está por los suelos y todo cuesta más trabajo. ¿Qué ha sido lo más difícil de tu día?",
                    "Cuando anda uno agüitado o bajoneado, hasta las cosas normales pesan el doble. ¿Qué te tiene así hoy?"
                ))
            )
            2 -> Respuesta(
                elegir("tristeza_2", listOf(
                    "No tienes que resolverlo todo hoy. A veces ponerlo en palabras ayuda a que no dé tantas vueltas por dentro. ¿Qué te pegó más de $eco?",
                    "Si miramos $eco sin juzgarlo, ¿qué es lo que más necesitas ahorita: desahogarte, descansar o distraerte?"
                ))
            )
            else -> Respuesta(
                elegir("tristeza_3", listOf(
                    "Si esto no es solo un mal día sino algo que vienes arrastrando hace semanas, merece más que quedarse guardado. Tu Red de ayuda y la Línea de la Vida están ahí para acompañarte.",
                    "No tienes que pasar un bajón tan pesado ${solo(t)}. Si sientes que no puedes con ello, usa tu Red de ayuda."
                )),
                sugerirRedAyuda = true
            )
        }

        Tema.MEJORIA -> when (etapa) {
            1 -> Respuesta(
                elegir("mejoria_1", listOf(
                    "Qué bueno, en serio. Y no fue casualidad: algo hiciste o algo cambió a tu favor. ¿Qué crees que ayudó?",
                    "Se siente bien leer un respiro así. ¿Cómo notas el cambio ahorita en comparación con hace un rato?"
                ))
            )
            2 -> Respuesta(
                elegir("mejoria_2", listOf(
                    "Guarda este momento en tu Diario mientras lo tienes fresco. Cuando vuelva una semana pesada, recordar qué te sirvió te va a dar ventaja.",
                    "Anotar qué te ayudó con $eco es un buen ancla para los días en que vuelva a apretar el estrés o el antojo."
                ))
            )
            else -> Respuesta(
                elegir("mejoria_3", listOf(
                    "Me da gusto que vayas más ${tranquilo(t)}. Aquí sigo cuando quieras platicar o revisar cómo vas.",
                    "Qué buen avance. Mantén lo que te está haciendo bien y aquí estoy si vuelve a hacer falta."
                ))
            )
        }

        Tema.DESPEDIDA -> when (etapa) {
            1 -> Respuesta(
                elegir("despedida_1", listOf(
                    "Va, cuídate mucho. Aquí estoy cuando quieras volver.",
                    "Órale, que te vaya bien. Cuando quieras platicar, aquí sigo."
                ))
            )
            2 -> Respuesta(
                elegir("despedida_2", listOf(
                    "Que descanses. Si más tarde se pone pesado el día o el antojo, ya sabes dónde encontrarme.",
                    "Nos leemos luego. Procura cuidarte y bajarle al ritmo si vienes cansado."
                ))
            )
            else -> Respuesta(
                elegir("despedida_3", listOf(
                    "Va, nos vemos. Aquí queda el espacio abierto.",
                    "Hasta luego, cuídate."
                ))
            )
        }

        Tema.SALUDO -> when (etapa) {
            1 -> Respuesta(
                elegir("saludo_1", listOf(
                    "Qué tal, ¿cómo viene el día?",
                    "Hola, ¿cómo andas hoy? ¿Traes algo en mente o nomás querías pasar a ver qué tal?"
                ))
            )
            2 -> Respuesta(
                elegir("saludo_2", listOf(
                    "Aquí ando. ¿Cómo sientes el ánimo ahorita?",
                    "Todo bien por aquí. ¿Qué te trae hoy por el chat?"
                ))
            )
            else -> Respuesta(
                elegir("saludo_3", listOf(
                    "Dime, aquí te leo.",
                    "Aquí sigo, ¿qué quieres platicar hoy?"
                ))
            )
        }

        Tema.CASUAL -> when (etapa) {
            1 -> Respuesta(
                elegir("casual_1", listOf(
                    "Órale, cuéntame. Aquí no todo tiene que ser pesado, también se vale platicar de cosas normales.",
                    "Va, le entramos a lo tranquilo. ¿Qué traes entre manos o qué andas haciendo?"
                ))
            )
            2 -> Respuesta(
                elegir("casual_2", listOf(
                    "Suena bien, a veces cambiar de aire con cosas cotidianas despeja bastante. ¿Cómo te ha ido con eso?",
                    "Qué chido que tengas ratos para distraerte. ¿Qué es lo que más te gusta de eso?"
                ))
            )
            else -> Respuesta(
                elegir("casual_3", listOf(
                    "Te confieso mi límite: soy un asistente local enfocado en bienestar emocional y consumo, así que de cultura general ando limitado. Pero de cómo te sientes o cómo vas con tus metas, aquí estamos.",
                    "Mi especialidad es acompañarte en lo emocional o en tu proceso frente al consumo; si en algún momento quieres tocar eso, aquí estoy."
                ))
            )
        }

        Tema.GENERAL -> when (etapa) {
            1 -> Respuesta(
                elegir("general_1", listOf(
                    "Te leo con calma. Si pudieras poner en una idea qué es lo que más te mueve ahorita, ¿qué dirías?",
                    "Aquí estoy. ¿Sientes que hoy traes la mente tranquila o hay algo que te esté haciendo ruido?",
                    "Va, dime qué traes en la cabeza hoy. ¿Va más por el lado emocional o por algún tema de consumo?"
                ))
            )
            2 -> Respuesta(
                elegir("general_2", listOf(
                    "Entiendo. A veces cuesta ponerle nombre exacto a lo que sentimos, pero irlo desmenuzando ayuda. ¿Qué es lo que más te pesa de esto?",
                    "Si nos enfocamos en el hoy: ¿qué necesitas ahorita mismo para sentirte un poco mejor o más en control?"
                ))
            )
            else -> Respuesta(
                elegir("general_3", listOf(
                    "Si quieres, dime algo concreto: ¿qué te ayudaría ahorita, aunque sea poquito? Puede ser desahogarte, ver opciones para bajar la tensión o revisar tu Red de ayuda.",
                    "Aquí sigo sin presionarte. Cuando quieras hablar de cómo te sientes emocionalmente o de algún antojo o recaída, dime."
                ))
            )
        }
    }

    data class Respuesta(val texto: String, val sugerirRedAyuda: Boolean = false)
}