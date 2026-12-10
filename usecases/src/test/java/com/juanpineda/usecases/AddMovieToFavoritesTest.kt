package com.juanpineda.usecases

import com.juanpineda.data.repository.MoviesRepository
import com.juanpineda.mymovies.testshared.mockedMovie
import com.nhaarman.mockitokotlin2.verify
import com.nhaarman.mockitokotlin2.whenever
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner

@RunWith(MockitoJUnitRunner::class)
class AddMovieToFavoritesTest {

    @Mock
    lateinit var moviesRepository: MoviesRepository

    private lateinit var addMovieToFavorites: AddMovieToFavorites

    @Before
    fun setUp() {
        addMovieToFavorites = AddMovieToFavorites(moviesRepository)
    }

    @Test
    fun `invoke calls movies repository`() {
        runBlocking {
            val movie = mockedMovie.copy(id = 1)

            addMovieToFavorites(movie)

            verify(moviesRepository).setMovieFavorite(movie, true)
        }
    }

    @Test
    fun `movie becomes favorite`() {
        runBlocking {
            val movie = mockedMovie.copy(id = 1, favorite = false)
            whenever(moviesRepository.setMovieFavorite(movie, true))
                .thenReturn(movie.copy(favorite = true))

            val result = addMovieToFavorites(movie)

            assertTrue(result.favorite)
        }
    }

    @Test
    fun `adding an already favorite movie keeps it favorite`() {
        runBlocking {
            val movie = mockedMovie.copy(id = 1, favorite = true)
            whenever(moviesRepository.setMovieFavorite(movie, true)).thenReturn(movie)

            val result = addMovieToFavorites(movie)

            assertTrue(result.favorite)
        }
    }
}
