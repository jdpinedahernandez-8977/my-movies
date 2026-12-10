package com.juanpineda.mymovies.ui.chat

import com.google.firebase.ai.FirebaseAI
import com.google.firebase.ai.GenerativeModel

/**
 * Frontera con el modelo de lenguaje.
 *
 * Es el UNICO punto del proyecto que puede conocer el SDK de IA
 * (regla R7 de docs/harness/10-architecture.md). Gracias a ella el ChatViewModel se
 * prueba con un doble, sin red ni credenciales.
 */
interface ChatAssistant {

    /** Envia el prompt de sistema. Silencioso si falla: la conversacion puede seguir. */
    suspend fun primeSession()

    /** Un turno de conversacion. Lanza excepcion si el modelo no responde. */
    suspend fun send(message: String): String

    /** Titulo de pelicula detectado en [text], o cadena vacia si no hay intencion de busqueda. */
    suspend fun extractMovieName(text: String): String
}

/**
 * Implementacion con Gemini a traves de Firebase AI.
 *
 * Modelo por defecto: gemini-2.5-flash-lite, el mas barato con calidad suficiente
 * (docs/harness/60-ai-guidelines.md, regla 7). Cambiarlo requiere un ADR.
 */
class FirebaseChatAssistant(
    modelName: String = DEFAULT_MODEL
) : ChatAssistant {

    private val generativeModel: GenerativeModel =
        FirebaseAI.instance.generativeModel(modelName = modelName)

    private val chat by lazy { generativeModel.startChat() }

    override suspend fun primeSession() {
        runCatching { chat.sendMessage(ChatPrompts.SYSTEM) }
    }

    override suspend fun send(message: String): String =
        chat.sendMessage(message).text.orEmpty()

    override suspend fun extractMovieName(text: String): String {
        val answer = runCatching {
            generativeModel.generateContent(ChatPrompts.movieNameExtraction(text)).text
        }.getOrNull()?.trim().orEmpty()

        return if (answer.isEmpty() || answer.equals(ChatPrompts.NO_MOVIE, ignoreCase = true)) {
            ""
        } else {
            answer
        }
    }

    companion object {
        const val DEFAULT_MODEL = "gemini-2.5-flash-lite"
    }
}
