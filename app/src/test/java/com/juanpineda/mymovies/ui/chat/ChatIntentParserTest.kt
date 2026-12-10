package com.juanpineda.mymovies.ui.chat

import org.junit.Assert.assertEquals
import org.junit.Test

class ChatIntentParserTest {

    @Test
    fun `detects the add favorite order`() {
        listOf(
            "guarda esta pelicula en mi lista de favoritos",
            "Guarda esta película en favoritos",
            "añádela a favoritos",
            "anadela a favoritos",
            "agrégala a mis favoritas",
            "marca esta peli como favorita",
            "AGREGA LA PELICULA A FAVORITOS",
            "add it to my favorites"
        ).forEach {
            assertEquals("fallo con: $it", ChatIntent.AddFavorite, ChatIntentParser.parse(it))
        }
    }

    @Test
    fun `a question about favorites is not an order`() {
        listOf(
            "cual es tu pelicula favorita",
            "¿cuales son las favoritas del publico?",
            "hablame de las peliculas favoritas de la critica"
        ).forEach {
            assertEquals("fallo con: $it", ChatIntent.Conversation, ChatIntentParser.parse(it))
        }
    }

    @Test
    fun `an action without a target is not an order`() {
        assertEquals(ChatIntent.Conversation, ChatIntentParser.parse("guarda silencio"))
        assertEquals(ChatIntent.Conversation, ChatIntentParser.parse("marca el minuto 30"))
    }

    @Test
    fun `regular conversation is not an order`() {
        listOf(
            "hola",
            "recomiendame una pelicula de ciencia ficcion",
            "que sabes de Interstellar",
            ""
        ).forEach {
            assertEquals("fallo con: $it", ChatIntent.Conversation, ChatIntentParser.parse(it))
        }
    }

    @Test
    fun `action words are matched as whole words`() {
        // "marcador" contiene "marca", pero no es una orden
        assertEquals(
            ChatIntent.Conversation,
            ChatIntentParser.parse("el marcador de favoritos de la web")
        )
    }
}
