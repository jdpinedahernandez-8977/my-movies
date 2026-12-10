package com.juanpineda.mymovies.ui.chat

/**
 * Intencion detectada en el mensaje del usuario.
 *
 * Se clasifica con reglas deterministas, no con el modelo: es instantaneo, gratis,
 * reproducible y testeable sin red (docs/harness/60-ai-guidelines.md, regla 3).
 */
sealed class ChatIntent {
    /** "guarda esta pelicula en favoritos" */
    object AddFavorite : ChatIntent()

    /** Cualquier otra cosa: va al modelo. */
    object Conversation : ChatIntent()
}

object ChatIntentParser {

    private val ACTION_WORDS = listOf(
        "guarda", "guardar", "guardame", "guardala", "guardalo",
        "anade", "anadir", "anademe", "anadela", "anadelo",
        "agrega", "agregar", "agregame", "agregala", "agregalo",
        "marca", "marcar", "marcala", "marcalo",
        "add", "save"
    )

    private val TARGET_WORDS = listOf(
        "favorito", "favoritos", "favorita", "favoritas",
        "mi lista", "mis peliculas", "favourite", "favorite"
    )

    /**
     * Clasifica [text]. Exige una palabra de accion Y una de destino, para no confundir
     * "cual es tu pelicula favorita" (pregunta) con "guardala en favoritos" (orden).
     */
    fun parse(text: String): ChatIntent {
        val normalized = normalize(text)
        val hasAction = ACTION_WORDS.any { normalized.containsWord(it) }
        val hasTarget = TARGET_WORDS.any { normalized.contains(it) }
        return if (hasAction && hasTarget) ChatIntent.AddFavorite else ChatIntent.Conversation
    }

    /** Minusculas y sin acentos, para que "añádela" y "anadela" se traten igual. */
    private fun normalize(text: String): String = text
        .lowercase()
        .replace('á', 'a').replace('é', 'e').replace('í', 'i')
        .replace('ó', 'o').replace('ú', 'u').replace('ü', 'u')
        .replace('ñ', 'n')

    /** Coincidencia por palabra completa: evita que "marca" case dentro de "marcador". */
    private fun String.containsWord(word: String): Boolean =
        Regex("(^|[^a-z0-9])${Regex.escape(word)}([^a-z0-9]|$)").containsMatchIn(this)
}
