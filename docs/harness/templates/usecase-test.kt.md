# Plantilla — test de caso de uso

`usecases/src/test/java/com/juanpineda/usecases/<Nombre>Test.kt`

```kotlin
package com.juanpineda.usecases

import com.juanpineda.data.repository.MoviesRepository
import com.juanpineda.mymovies.testshared.mockedMovie
import com.nhaarman.mockitokotlin2.verify
import com.nhaarman.mockitokotlin2.whenever
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner

@RunWith(MockitoJUnitRunner::class)
class <Nombre>Test {

    @Mock
    lateinit var moviesRepository: MoviesRepository

    private lateinit var <nombre>: <Nombre>

    @Before
    fun setUp() {
        <nombre> = <Nombre>(moviesRepository)
    }

    @Test
    fun `invoke delegates on the repository`() = runBlocking {
        val movie = mockedMovie.copy(id = 1)
        whenever(moviesRepository.<metodo>(...)).thenReturn(movie)

        <nombre>(...)

        verify(moviesRepository).<metodo>(...)
    }

    @Test
    fun `<comportamiento esperado>`() = runBlocking {
        // ...
    }
}
```

Mínimo dos tests: que delega en el repositorio, y el comportamiento observable.
