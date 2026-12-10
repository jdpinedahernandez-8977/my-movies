package com.juanpineda.usecases

import com.juanpineda.data.repository.MoviesRepository
import com.juanpineda.mymovies.testshared.mockedMovie
import com.nhaarman.mockitokotlin2.verify
import com.nhaarman.mockitokotlin2.whenever
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner

@RunWith(MockitoJUnitRunner::class)
class SearchMoviesTest {

    @Mock
    lateinit var moviesRepository: MoviesRepository

    private lateinit var searchMovies: SearchMovies

    @Before
    fun setUp() {
        searchMovies = SearchMovies(moviesRepository)
    }

    @Test
    fun `invoke calls movies repository`() {
        runBlocking {
            searchMovies("Inception")

            verify(moviesRepository).searchMovies("Inception")
        }
    }

    @Test
    fun `returns the movies found`() {
        runBlocking {
            val movies = listOf(mockedMovie.copy(id = 1), mockedMovie.copy(id = 2))
            whenever(moviesRepository.searchMovies("Inception")).thenReturn(movies)

            val result = searchMovies("Inception")

            assertEquals(movies, result)
        }
    }

    @Test
    fun `returns empty list when nothing is found`() {
        runBlocking {
            whenever(moviesRepository.searchMovies("zzzz")).thenReturn(emptyList())

            assertTrue(searchMovies("zzzz").isEmpty())
        }
    }
}
