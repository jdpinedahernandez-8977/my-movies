package com.juanpineda.data.repository

import com.juanpineda.data.result.ResultHandler
import com.juanpineda.data.result.SuccessResponse
import com.juanpineda.data.result.onError
import com.juanpineda.data.result.onSuccess
import com.juanpineda.data.source.LocalDataSource
import com.juanpineda.data.source.RemoteDataSource
import com.juanpineda.domain.Movie
import kotlinx.coroutines.flow.Flow

class MoviesRepository(
    private val localDataSource: LocalDataSource,
    private val remoteDataSource: RemoteDataSource,
    private val regionRepository: RegionRepository,
    private val apiKey: String
) {

    suspend fun getPopularMovies(): ResultHandler<Flow<List<Movie>>> {
        lateinit var result: ResultHandler<Flow<List<Movie>>>
        if (localDataSource.isEmpty())
            remoteDataSource.getPopularMovies(apiKey, regionRepository.findLastRegion())
                .onSuccess {
                    localDataSource.saveMovies(it)
                    result = SuccessResponse(localDataSource.getPopularMovies())
                }.onError {
                    result = this
                }
        else result = SuccessResponse(localDataSource.getPopularMovies())
        return result
    }

    suspend fun findById(id: Int): Movie = localDataSource.findById(id)

    suspend fun toggleMovieFavorite(movieId: Int): Movie =
        with(localDataSource.findById(movieId)) {
            copy(favorite = !favorite).also { localDataSource.update(it) }
        }

    /**
     * Marca o desmarca una pelicula como favorita de forma idempotente.
     *
     * A diferencia de [toggleMovieFavorite], acepta peliculas que todavia no estan en la
     * base de datos local (por ejemplo, las que llegan de una busqueda en el chat): las
     * guarda primero. [LocalDataSource.saveMovies] inserta con IGNORE, asi que no pisa
     * los datos de una pelicula ya almacenada.
     */
    suspend fun setMovieFavorite(movie: Movie, favorite: Boolean): Movie {
        localDataSource.saveMovies(listOf(movie))
        return localDataSource.findById(movie.id)
            .copy(favorite = favorite)
            .also { localDataSource.update(it) }
    }

    suspend fun rateMovie(movieId: Int, vote: Float): Movie =
        with(localDataSource.findById(movieId)) {
            copy(myVote = vote).also { localDataSource.update(it) }
        }

    suspend fun getMovieImages(id: Int) = remoteDataSource.getMovieImages(apiKey, id)

    suspend fun searchMovies(query: String): List<Movie> {
        val result = remoteDataSource.searchMovies(apiKey, query)
        return when (result) {
            is SuccessResponse -> result.data
            else -> emptyList()
        }
    }

    suspend fun saveMovie(movie: Movie) {
        localDataSource.saveMovies(listOf(movie))
    }
}