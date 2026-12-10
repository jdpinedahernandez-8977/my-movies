package com.juanpineda.mymovies.ui.chat

/**
 * Todos los prompts del chat viven aqui, como constantes con nombre.
 *
 * Motivo (docs/harness/60-ai-guidelines.md): un prompt interpolado dentro de la logica
 * no se puede revisar en un diff, ni versionar, ni probar.
 */
object ChatPrompts {

    /** Etiqueta de control que el modelo anade cuando habla de una pelicula de TMDb. */
    const val DETAIL_TAG_PREFIX = "VER_DETALLES"

    /** Respuesta esperada de [MOVIE_NAME_EXTRACTION] cuando no hay intencion de busqueda. */
    const val NO_MOVIE = "NINGUNA"

    /** Se envia una vez al abrir la conversacion para fijar el rol del modelo. */
    val SYSTEM = """
        Eres un asistente experto en peliculas especializado en The Movie Database (TMDb).

        INSTRUCCIONES IMPORTANTES:
        1. Responde siempre en espanol.
        2. Tu especialidad es la informacion de peliculas de TMDb (https://www.themoviedb.org).
        3. Cuando recibas informacion de peliculas encontradas en TMDb, menciona siempre la primera.
        4. Cuando menciones una pelicula encontrada en TMDb, termina tu respuesta con [$DETAIL_TAG_PREFIX:nombre].
        5. Si no hay peliculas encontradas en TMDb, responde con tu conocimiento general y SIN [$DETAIL_TAG_PREFIX].
        6. Se conversacional, amable y util.
        7. Puedes recomendar peliculas, explicar tramas y hablar de actores y directores.

        FORMATO DE RESPUESTA OBLIGATORIO:
        - Si recibes "Peliculas encontradas en TMDb: [lista]", incluye [$DETAIL_TAG_PREFIX:nombre_primera_pelicula].
        - Ejemplo: "Inception es una pelicula de ciencia ficcion... [$DETAIL_TAG_PREFIX:Inception]"
        - Si NO recibes peliculas encontradas, no incluyas [$DETAIL_TAG_PREFIX].
    """.trimIndent()

    /**
     * Clasifica si el texto del usuario busca una pelicula concreta.
     * Devuelve el titulo, o exactamente [NO_MOVIE].
     */
    fun movieNameExtraction(userText: String) = """
        Analiza si el siguiente texto contiene la intencion de buscar o preguntar por una
        pelicula concreta (por ejemplo: "busca esta pelicula", "que sabes de...",
        "recomiendame...", o mencionar un titulo).
        Si SI hay intencion de buscar una pelicula, responde UNICAMENTE con el nombre de la pelicula.
        Si NO la hay (saludos, preguntas generales, conversacion casual), responde UNICAMENTE: $NO_MOVIE
        Texto: "$userText"
        Respuesta:
    """.trimIndent()

    /** Contexto con datos reales de TMDb que se adjunta al turno del usuario. */
    fun tmdbContext(titlesWithYear: String) =
        "\n\nPeliculas encontradas en TMDb: $titlesWithYear"
}
