package com.upiicsa.pasoapaso.asistente

import com.upiicsa.pasoapaso.seguridad.Tratamiento

class MotorChatLocal : MotorChatAsistente {

    private var turno = 0
    private var ultimoTema: String = "general"

    override fun procesarMensaje(
        mensajeUsuario: String,
        tratamiento: Tratamiento
    ): RespuestaMotorChat {
        turno++
        val texto = mensajeUsuario.lowercase().trim()

        val solo = when (tratamiento) {
            Tratamiento.MASCULINO -> "solo"
            Tratamiento.FEMENINO -> "sola"
            Tratamiento.NEUTRO -> "en soledad"
        }

        val cansado = when (tratamiento) {
            Tratamiento.MASCULINO -> "cansado"
            Tratamiento.FEMENINO -> "cansada"
            Tratamiento.NEUTRO -> "con agotamiento"
        }

        // 1. Prioridad máxima: crisis o autolesión
        val palabrasCrisis = listOf(
            "suicid", "matarme", "no quiero vivir", "quitarme la vida",
            "hacerme daño", "cortarme", "morirme", "ya no aguanto más",
            "desaparecer", "acabar con todo"
        )
        if (palabrasCrisis.any { texto.contains(it) }) {
            ultimoTema = "crisis"
            return RespuestaMotorChat(
                texto = "Tu vida y tu bienestar importan mucho. No tienes que pasar por esto $solo. Acércate ahora mismo a tu contacto de confianza o llama gratis a la Línea de la Vida (800 911 2000), atienden las 24 horas.",
                esAlertaCrisis = true,
                sugerirRedAyuda = true
            )
        }

        // 2. Preguntas sobre "para qué sirve / a qué ayuda" lo que se acaba de sugerir
        val pideExplicacion = listOf(
            "a que me ayudara", "a qué me ayudara", "a que me ayudaria", "a qué me ayudaría",
            "para que sirve", "para qué sirve", "de que sirve", "de qué sirve",
            "como ayuda", "cómo ayuda", "por que eso", "por qué eso"
        )
        if (pideExplicacion.any { texto.contains(it) }) {
            val explicacion = when (ultimoTema) {
                "ansiedad", "despejar" ->
                    "Cuando traes mucho estrés o saturación, tu mente se queda dando vueltas en el futuro o en los pendientes. Fijarte en cosas físicas alrededor o bajar el ritmo del aire le da una señal a tu sistema nervioso para bajar revoluciones y recuperar claridad antes de decidir qué hacer."
                "escuela" ->
                    "Partir lo pesado en un paso pequeño evita que te paralices por el volumen total. Terminar algo concreto, aunque sea chico, te devuelve sensación de avance y baja la tensión."
                "presion_social" ->
                    "Tener una respuesta lista o alejarte un momento reduce el impulso de ceder por compromiso y te ayuda a actuar según lo que tú quieres, no por la prisa del momento."
                "pareja" ->
                    "Pausar y ordenar lo que sientes antes de hablar evita que la conversación se vuelva una discusión o un malentendido más grande. Ayuda a decir con más claridad qué te duele o qué necesitas."
                "amigos" ->
                    "Entender qué parte de la situación te afecta más te ayuda a ver si necesitas aclarar algo con calma, poner un límite o buscar un espacio donde te sientas más cómodo."
                else ->
                    "Hacer una pausa corta ayuda a separar lo que estás sintiendo en el momento de lo que realmente tienes que resolver hoy. A veces basta con bajar un cambio para pensar con más calma."
            }
            return RespuestaMotorChat(texto = explicacion)
        }

        // 3. Petición explícita de opciones o ideas para despejarse
        val pideOpciones = listOf(
            "opciones", "ideas", "que puedo hacer", "qué puedo hacer",
            "despejarme", "distraerme", "algo para relajarme", "recomiendas"
        )
        if (pideOpciones.any { texto.contains(it) }) {
            ultimoTema = "despejar"
            return RespuestaMotorChat(
                texto = elegirVariante(
                    listOf(
                        "Aquí tienes varias opciones sencillas para despejarte un rato:\n" +
                                "1. Poner música que te guste y cerrar los ojos 5 minutos.\n" +
                                "2. Caminar un poco, tomar agua o lavarte la cara.\n" +
                                "3. Cambiar de actividad un rato (ver algo ligero o jugar algo corto).\n" +
                                "4. Escribir en tu Diario qué te tiene más pesado para sacarlo de la cabeza.\n" +
                                "¿Cuál de esas se siente más viable ahorita?",
                        "Puedes probar alguna de estas según cómo estés:\n" +
                                "• Si tienes la cabeza saturada: 10 minutos sin pantallas, estirándote o tomando aire.\n" +
                                "• Si necesitas sentir avance: elegir un solo pendiente pequeño de 15 minutos.\n" +
                                "• Si quieres soltar tensión: poner tu playlist favorita o hablar con alguien de confianza.\n" +
                                "¿Qué te late más probar hoy?"
                    )
                )
            )
        }

        // 4. Presión social / amigos o grupo que incitan a conductas de riesgo
        val palabrasPresionSocial = listOf(
            "incitan", "presionan", "obligan", "dicen que", "burlan", "fumar",
            "tomar", "alcohol", "droga", "drogas", "probar", "hacer esas cosas",
            "no quiero quedar mal"
        )
        if (palabrasPresionSocial.any { texto.contains(it) }) {
            ultimoTema = "presion_social"
            return RespuestaMotorChat(
                texto = elegirVariante(
                    listOf(
                        "Que te insistan o te hagan sentir que quedas mal pesa mucho, sobre todo cuando quieres llevarte bien. ¿Qué es lo que te están insistiendo que hagas y qué parte de eso es la que más te incomoda?",
                        "Cuando el grupo presiona, es fácil dudar de uno mismo. No tienes que dar un gran discurso: un 'hoy no me late' o cambiar de plan un rato ya es marcar un límite. ¿Cómo se portan contigo cuando dices que no?"
                    )
                ),
                sugerirRedAyuda = true
            )
        }

        // 5. Pareja, noviazgo o relaciones afectivas
        val palabrasPareja = listOf(
            "pareja", "novio", "novia", "esposo", "esposa", "relación", "relacion",
            "pelea con mi", "terminamos", "cortamos", "celos", "tóxico", "toxico",
            "tóxica", "toxica", "me ignora", "no me habla"
        )
        if (palabrasPareja.any { texto.contains(it) }) {
            ultimoTema = "pareja"
            return RespuestaMotorChat(
                texto = elegirVariante(
                    listOf(
                        "Los temas de pareja suelen pegar muy fuerte porque involucran afecto y expectativas cercanas. ¿Qué fue lo que pasó exactamente y cómo te sientes tú con esa situación?",
                        "Cuando hay tensión o distancia con tu pareja, cuesta concentrarse en cualquier otra cosa. ¿Sientes que es algo que se puede hablar con calma o necesitas primero bajar un poco el enojo o la tristeza?",
                        "En una relación sana no tendrías que vivir con miedo o desgaste constante. ¿Qué es lo que más te está doliendo o preocupando ahorita?"
                    )
                )
            )
        }

        // 6. Amigos y vida social (malentendidos, distanciamiento, convivir o salir)
        val palabrasAmigosGeneral = listOf(
            "amigos", "amigo", "amiga", "amistad", "amistades", "compañeros",
            "salir", "platicar con alguien", "me siento excluido", "me siento excluida",
            "nos distanciamos", "pelee con un amigo", "pelee con mi amigo", "grupo"
        )
        if (palabrasAmigosGeneral.any { texto.contains(it) }) {
            ultimoTema = "amigos"
            return RespuestaMotorChat(
                texto = elegirVariante(
                    listOf(
                        "A veces con las amistades hay malentendidos, distanciamiento o simplemente se siente que no estamos en la misma sintonía. ¿Qué pasó con tus amigos o qué es lo que buscas ahorita?",
                        "Estar cerca de personas con las que te sientes cómodo ayuda mucho, pero cuando hay roces o te sientes fuera de lugar también cansa. ¿Quieres contarme qué ocurrió?",
                        "Si necesitas desconectarte un rato o hablar con alguien de confianza sobre lo que pasa con tu grupo, vale la pena buscar un espacio donde te sientas escuchado sin juzgar."
                    )
                )
            )
        }

        // 7. Escuela, tareas, exámenes y sobrecarga académica
        val palabrasEscuela = listOf(
            "escuela", "tarea", "tareas", "examen", "exámenes", "examenes",
            "proyecto", "proyectos", "calificación", "reprobar", "universidad",
            "clase", "clases", "maestro", "profesor", "estudiar", "ets"
        )
        if (palabrasEscuela.any { texto.contains(it) }) {
            ultimoTema = "escuela"
            return RespuestaMotorChat(
                texto = elegirVariante(
                    listOf(
                        "Cuando se juntan entregas, proyectos y exámenes, todo parece urgente al mismo tiempo y termina agotando. ¿Qué es lo que más te está apretando ahorita: el tiempo, no saber por dónde empezar o el cansancio?",
                        "Estar $cansado por tanta carga académica es súper común cuando llevas semanas corriendo. Si tuvieras que elegir solo un pendiente para avanzar un poquito hoy, ¿cuál sería?"
                    )
                )
            )
        }

        // 8. Familia o problemas en casa
        val palabrasFamilia = listOf(
            "familia", "papá", "papa", "mamá", "mama", "padres", "hermano",
            "hermana", "casa", "pelea", "discutí", "discusion", "regañaron"
        )
        if (palabrasFamilia.any { texto.contains(it) }) {
            ultimoTema = "familia"
            return RespuestaMotorChat(
                texto = elegirVariante(
                    listOf(
                        "Cuando hay tensión en casa cuesta descansar de verdad porque no hay un respiro claro. ¿Pasó algo puntual hoy o ya viene acumulándose desde hace días?",
                        "En discusiones o roces familiares a veces conviene no resolverlo todo en caliente. ¿Tienes algún espacio tranquilo donde puedas estar un rato antes de hablarlo?"
                    )
                )
            )
        }

        // 9. Ansiedad, estrés, pánico o necesidad de respirar
        val palabrasAnsiedad = listOf(
            "ansiedad", "ansioso", "ansiosa", "abrumado", "abrumada", "estrés",
            "estres", "respirar", "calmarme", "nervios", "miedo", "pánico",
            "panico", "pecho", "acelerado", "no puedo dormir", "insomnio"
        )
        if (palabrasAnsiedad.any { texto.contains(it) }) {
            ultimoTema = "ansiedad"
            return RespuestaMotorChat(
                texto = elegirVariante(
                    listOf(
                        "Suena a que traes la cabeza bien cargada. Si quieres, hacemos algo rápido: inhala en 4 segundos, sostén 4 y exhala lento en 6, un par de veces. ¿Cómo sientes el cuerpo ahorita?",
                        "Cuando el estrés se acumula cuesta hasta concentrarse. Si no quieres ejercicios largos, dime qué es lo que más te está pesando en este momento y lo vamos viendo."
                    )
                )
            )
        }

        // 10. Tristeza, desánimo o soledad
        val palabrasTristeza = listOf(
            "triste", "tristeza", "llorar", "llorando", "soledad", "vacío",
            "vacio", "desánimo", "desanimo", "mal día", "mal dia", "deprimido",
            "deprimida", "nadie me entiende", "no valgo"
        )
        if (palabrasTristeza.any { texto.contains(it) }) {
            ultimoTema = "tristeza"
            return RespuestaMotorChat(
                texto = elegirVariante(
                    listOf(
                        "Se siente pesado cuando el ánimo está por los suelos y parece que nadie conecta con lo que estás viviendo. ¿Qué ha sido lo más difícil de tu día?",
                        "No tienes que tenerlo todo resuelto hoy; a veces solo contar qué pasó ayuda a que no se quede todo adentro. ¿Quieres platicarme qué detonó este bajón?"
                    )
                )
            )
        }

        // 11. Mejoría, alivio o agradecimiento
        val palabrasMejoria = listOf(
            "mejor", "tranquilo", "tranquila", "calma", "gracias", "ayudó",
            "ayudo", "sirvió", "sirvio", "bien", "alivio", "más ligero", "mas ligero"
        )
        if (palabrasMejoria.any { texto.contains(it) }) {
            ultimoTema = "mejoria"
            return RespuestaMotorChat(
                texto = elegirVariante(
                    listOf(
                        "Qué bueno que ya se siente un poco más ligero el ambiente. Si quieres, anota en tu Diario qué te sirvió hoy para tenerlo a la mano cuando vuelva una semana pesada.",
                        "Me alegra escuchar eso. Aquí sigue este espacio por si más tarde o mañana necesitas volver a hacer una pausa."
                    )
                )
            )
        }

        // 12. Saludos
        val palabrasSaludo = listOf("hola", "buenos días", "buenas tardes", "buenas noches", "hey", "qué tal", "que tal")
        if (palabrasSaludo.any { texto == it || texto.startsWith("$it ") || texto.startsWith("$it,") }) {
            return RespuestaMotorChat(
                texto = elegirVariante(
                    listOf(
                        "Hola, ¿cómo andas hoy? Cuéntame qué traes en mente o cómo ha estado tu día.",
                        "Hola, aquí estoy. ¿Qué necesitas hoy: desahogarte, bajar un poco el estrés o buscar alguna idea para despejarte?"
                    )
                )
            )
        }

        // 13. Respuesta abierta ligada al contexto actual
        val seguimiento = when (ultimoTema) {
            "pareja" -> "Sobre ese tema de pareja, ¿sientes que necesitas poner un límite, aclarar algo o simplemente desahogarte un poco antes de actuar?"
            "amigos" -> "Con lo de tus amigos, ¿qué te gustaría que cambiara o qué es lo que más te pesa de esa situación ahorita?"
            "escuela" -> "Sobre lo de la escuela, ¿sientes que el problema es más la falta de tiempo o que ya traes la mente agotada de tanto darle?"
            "presion_social" -> "En ese tema con los demás, ¿qué es lo que más te cuesta decir o hacer cuando te ponen en ese aprieto?"
            "ansiedad", "despejar" -> "Si quieres, dime si prefieres seguir platicando de lo que te estresa o probar alguna de las ideas para cambiar un poco el chip."
            else -> "Te sigo escuchando. Cuéntame un poco más de cómo lo estás viviendo tú para entender mejor qué te ayudaría ahorita."
        }
        return RespuestaMotorChat(texto = seguimiento)
    }

    private fun elegirVariante(opciones: List<String>): String {
        return opciones[turno % opciones.size]
    }
}