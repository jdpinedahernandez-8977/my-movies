package com.juanpineda.mymovies.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.juanpineda.domain.Movie
import com.juanpineda.usecases.AddMovieToFavorites
import com.juanpineda.usecases.SaveAndGetMovie
import com.juanpineda.usecases.SearchMovies
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val movie: Movie? = null
)

class ChatViewModel(
    private val assistant: ChatAssistant,
    private val searchMovies: SearchMovies,
    private val addMovieToFavorites: AddMovieToFavorites,
    private val saveAndGetMovie: SaveAndGetMovie
) : ViewModel() {

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    /** Evento de navegacion. La Activity lo consume y llama a [onNavigationHandled]. */
    private val _navigateToMovie = MutableStateFlow<Movie?>(null)
    val navigateToMovie: StateFlow<Movie?> = _navigateToMovie

    /** Ultima pelicula de la que se ha hablado: es a la que apunta "guardala en favoritos". */
    private var lastRecommendedMovie: Movie? = null

    init {
        viewModelScope.launch { assistant.primeSession() }
    }

    fun sendMessage(text: String) {
        viewModelScope.launch {
            _messages.value = _messages.value + ChatMessage(text, isUser = true)
            _isLoading.value = true
            try {
                when (ChatIntentParser.parse(text)) {
                    ChatIntent.AddFavorite -> handleAddFavorite()
                    ChatIntent.Conversation -> handleConversation(text)
                }
            } catch (e: Exception) {
                reply(ERROR_MESSAGE)
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Intencion ADD_FAVORITE: se resuelve en local, sin llamar al modelo.
     * La accion se confirma siempre de forma explicita.
     */
    private suspend fun handleAddFavorite() {
        val movie = lastRecommendedMovie
        if (movie == null) {
            reply(NO_MOVIE_IN_CONTEXT_MESSAGE)
            return
        }
        try {
            addMovieToFavorites(movie)
            reply(favoriteConfirmation(movie.title))
        } catch (e: Exception) {
            reply(FAVORITE_ERROR_MESSAGE)
        }
    }

    /** Turno normal: datos reales de TMDb primero, y el modelo solo redacta. */
    private suspend fun handleConversation(text: String) {
        val movieName = assistant.extractMovieName(text)
        val movies = if (movieName.isNotEmpty()) searchMovies(movieName) else emptyList()

        val context = if (movies.isNotEmpty()) {
            ChatPrompts.tmdbContext(
                movies.take(MAX_MOVIES_IN_CONTEXT)
                    .joinToString { "${it.title} (${it.releaseDate.take(4)})" }
            )
        } else {
            ""
        }

        val answer = assistant.send(text + context)
        val movie = pickReferencedMovie(answer, movies)
        if (movie != null) lastRecommendedMovie = movie

        reply(clean(answer), movie)
    }

    fun onMovieClicked(movie: Movie) {
        viewModelScope.launch {
            // La pelicula viene de una busqueda remota: hay que persistirla para que
            // DetailActivity pueda encontrarla por id.
            runCatching { saveAndGetMovie(movie) }
            _navigateToMovie.value = movie
        }
    }

    fun onNavigationHandled() {
        _navigateToMovie.value = null
    }

    private fun reply(text: String, movie: Movie? = null) {
        _messages.value = _messages.value + ChatMessage(text, isUser = false, movie = movie)
    }

    companion object {

        private const val MAX_MOVIES_IN_CONTEXT = 5

        const val ERROR_MESSAGE =
            "No he podido completar la consulta. Intentalo de nuevo en unos segundos."
        const val NO_MOVIE_IN_CONTEXT_MESSAGE =
            "No se a que pelicula te refieres. Busca una primero y te la guardo."
        const val FAVORITE_ERROR_MESSAGE =
            "No he podido guardar la pelicula en favoritos. Intentalo de nuevo."

        fun favoriteConfirmation(title: String) =
            "Listo, he anadido \"$title\" a tus favoritos."

        private val DETAIL_TAG = Regex("\\[${ChatPrompts.DETAIL_TAG_PREFIX}:.*?\\]")

        /**
         * Decide a que pelicula se refiere la respuesta del modelo.
         *
         * Hay respaldo porque el modelo no siempre respeta el formato pedido
         * (docs/harness/60-ai-guidelines.md, regla 5): primero la etiqueta de control,
         * luego un titulo mencionado literalmente, y nada si no hay resultados.
         */
        fun pickReferencedMovie(answer: String, movies: List<Movie>): Movie? {
            if (movies.isEmpty()) return null
            if (DETAIL_TAG.containsMatchIn(answer)) return movies.first()
            return movies.firstOrNull { answer.contains(it.title, ignoreCase = true) }
                ?: movies.first()
        }

        /** Quita la etiqueta de control y el Markdown que Compose no renderiza. */
        fun clean(answer: String): String = answer
            .replace(DETAIL_TAG, "")
            .replace(Regex("#{1,6}\\s"), "")
            .replace(Regex("\\*{1,3}(.*?)\\*{1,3}"), "$1")
            .replace(Regex("_{1,3}(.*?)_{1,3}"), "$1")
            .replace(Regex("^[\\-*+]\\s", RegexOption.MULTILINE), "• ")
            .replace(Regex("`{1,3}(.*?)`{1,3}"), "$1")
            .replace(Regex("\\[(.+?)\\]\\(.+?\\)"), "$1")
            .trim()
    }
}
