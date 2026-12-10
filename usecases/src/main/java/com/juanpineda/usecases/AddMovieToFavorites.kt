package com.juanpineda.usecases

import com.juanpineda.data.repository.MoviesRepository
import com.juanpineda.domain.Movie

/**
 * Anade una pelicula a la lista de favoritos del usuario.
 *
 * Es idempotente: pedirlo dos veces deja la pelicula igual de favorita. Acepta
 * peliculas que aun no estan en la base de datos local, como las que recomienda el chat.
 */
class AddMovieToFavorites(private val moviesRepository: MoviesRepository) {
    suspend operator fun invoke(movie: Movie): Movie =
        moviesRepository.setMovieFavorite(movie, favorite = true)
}
