package com.juanpineda.usecases

import com.juanpineda.data.repository.MoviesRepository
import com.juanpineda.mymovies.testshared.mockedMovie
import com.nhaarman.mockitokotlin2.inOrder
import com.nhaarman.mockitokotlin2.whenever
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner

@RunWith(MockitoJUnitRunner::class)
class SaveAndGetMovieTest {

    @Mock
    lateinit var moviesRepository: MoviesRepository

    private lateinit var saveAndGetMovie: SaveAndGetMovie

    @Before
    fun setUp() {
        saveAndGetMovie = SaveAndGetMovie(moviesRepository)
    }

    @Test
    fun `saves the movie before reading it back`() {
        runBlocking {
            val movie = mockedMovie.copy(id = 7)
            whenever(moviesRepository.findById(7)).thenReturn(movie)

            saveAndGetMovie(movie)

            inOrder(moviesRepository) {
                verify(moviesRepository).saveMovie(movie)
                verify(moviesRepository).findById(7)
            }
        }
    }

    @Test
    fun `returns the stored movie`() {
        runBlocking {
            val movie = mockedMovie.copy(id = 7)
            val stored = movie.copy(favorite = true)
            whenever(moviesRepository.findById(7)).thenReturn(stored)

            assertEquals(stored, saveAndGetMovie(movie))
        }
    }
}
