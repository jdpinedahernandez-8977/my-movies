package com.juanpineda.mymovies.ui.chat

import com.juanpineda.data.repository.MoviesRepository
import com.juanpineda.domain.Movie
import com.juanpineda.mymovies.testshared.mockedMovie
import com.juanpineda.usecases.AddMovieToFavorites
import com.juanpineda.usecases.SaveAndGetMovie
import com.juanpineda.usecases.SearchMovies
import com.nhaarman.mockitokotlin2.mock
import com.nhaarman.mockitokotlin2.verify
import com.nhaarman.mockitokotlin2.whenever
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Doble del asistente: el ViewModel se prueba sin red ni credenciales
 * (docs/harness/60-ai-guidelines.md, regla 9).
 */
private class FakeChatAssistant(
    var answer: String = "Respuesta del modelo",
    var movieName: String = ""
) : ChatAssistant {
    var primed = false
    val sent = mutableListOf<String>()

    override suspend fun primeSession() {
        primed = true
    }

    override suspend fun send(message: String): String {
        sent += message
        return answer
    }

    override suspend fun extractMovieName(text: String): String = movieName
}

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {

    private lateinit var assistant: FakeChatAssistant
    private lateinit var moviesRepository: MoviesRepository
    private lateinit var viewModel: ChatViewModel

    private val interstellar = mockedMovie.copy(id = 157336, title = "Interstellar")

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        assistant = FakeChatAssistant()
        moviesRepository = mock()
        viewModel = ChatViewModel(
            assistant,
            SearchMovies(moviesRepository),
            AddMovieToFavorites(moviesRepository),
            SaveAndGetMovie(moviesRepository)
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `primes the session on creation`() {
        assertTrue(assistant.primed)
    }

    @Test
    fun `without a movie in context it asks the user to search first`() {
        viewModel.sendMessage("guarda esta pelicula en favoritos")

        assertEquals(
            ChatViewModel.NO_MOVIE_IN_CONTEXT_MESSAGE,
            viewModel.messages.value.last().text
        )
    }

    @Test
    fun `add favorite saves the last recommended movie and confirms it`() = runBlocking {
        givenTheChatRecommended(interstellar)

        viewModel.sendMessage("guardala en mis favoritos")

        verify(moviesRepository).setMovieFavorite(interstellar, true)
        assertEquals(
            ChatViewModel.favoriteConfirmation("Interstellar"),
            viewModel.messages.value.last().text
        )
    }

    @Test
    fun `add favorite does not call the model`() = runBlocking {
        givenTheChatRecommended(interstellar)
        val callsBefore = assistant.sent.size

        viewModel.sendMessage("guardala en favoritos")

        assertEquals(callsBefore, assistant.sent.size)
    }

    @Test
    fun `a failure saving reports it instead of confirming`() = runBlocking {
        givenTheChatRecommended(interstellar)
        whenever(moviesRepository.setMovieFavorite(interstellar, true))
            .thenThrow(RuntimeException("db down"))

        viewModel.sendMessage("guardala en favoritos")

        assertEquals(
            ChatViewModel.FAVORITE_ERROR_MESSAGE,
            viewModel.messages.value.last().text
        )
    }

    @Test
    fun `a conversation turn adds real TMDb context to the prompt`() = runBlocking {
        givenTheChatRecommended(interstellar)

        assertTrue(assistant.sent.last().contains("Interstellar"))
    }

    @Test
    fun `the control tag never reaches the user`() = runBlocking {
        givenTheChatRecommended(interstellar)

        val shown = viewModel.messages.value.last().text
        assertTrue(shown.isNotEmpty())
        assertFalse(shown.contains("VER_DETALLES"))
    }

    @Test
    fun `pickReferencedMovie prefers the title actually mentioned`() {
        val movies = listOf(interstellar, mockedMovie.copy(id = 2, title = "Arrival"))

        val picked = ChatViewModel.pickReferencedMovie("Te recomiendo Arrival", movies)

        assertEquals("Arrival", picked?.title)
    }

    @Test
    fun `pickReferencedMovie returns null without results`() {
        assertEquals(null, ChatViewModel.pickReferencedMovie("lo que sea", emptyList()))
    }

    /** Deja al chat con [movie] como ultima pelicula recomendada. */
    private suspend fun givenTheChatRecommended(movie: Movie) {
        assistant.movieName = movie.title
        assistant.answer = "Te hablo de ${movie.title}. [VER_DETALLES:${movie.title}]"
        whenever(moviesRepository.searchMovies(movie.title)).thenReturn(listOf(movie))

        viewModel.sendMessage("que sabes de ${movie.title}")
    }
}
