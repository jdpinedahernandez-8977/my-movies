# Convenciones

Extraídas del código existente. Si una convención nueva choca con una de aquí,
gana ésta: la consistencia vale más que la preferencia personal.

## Paquetes

| Módulo | Paquete raíz |
|---|---|
| `domain` | `com.juanpineda.domain` |
| `data` | `com.juanpineda.data` (`.repository`, `.source`, `.result`, `.result.error`) |
| `usecases` | `com.juanpineda.usecases` (plano, sin subpaquetes) |
| `app` | `com.juanpineda.mymovies` (`.ui.<pantalla>`, `.data.database`, `.data.server`) |
| `testShared` | `com.juanpineda.mymovies.testshared` |

Las carpetas son `src/main/java/...` aunque el código sea Kotlin. No cambiarlo.

## Nomenclatura

| Elemento | Regla | Ejemplo |
|---|---|---|
| Caso de uso | Verbo en imperativo + sustantivo, una clase por archivo | `GetPopularMovies`, `AddMovieToFavorites` |
| Repositorio | `<Entidad>Repository` | `MoviesRepository` |
| DataSource | `<Tecnología>DataSource` implementando `<Local\|Remote>DataSource` | `RoomDataSource`, `TheMovieDbDataSource` |
| ViewModel | `<Pantalla>ViewModel` | `DetailViewModel` |
| Activity | `<Pantalla>Activity` | `ChatActivity` |
| Adapter | `<Contexto>Adapter` | `MoviesAdapter` |
| Test | `<ClaseBajoPrueba>Test` | `ToggleMovieFavoriteTest` |
| Test de integración | `<Pantalla>IntegrationTests` | `MainIntegrationTests` |
| Nombre de test | Backticks, en inglés, describiendo el comportamiento | ``fun `favorite movie becomes unfavorite`()`` |
| Constantes de red | `UPPER_SNAKE` de nivel superior | `BASE_URL` |

## Casos de uso

Una sola responsabilidad, dependencias por constructor, cuerpo de una expresión.

```kotlin
package com.juanpineda.usecases

class SearchMovies(private val moviesRepository: MoviesRepository) {
    suspend operator fun invoke(query: String): List<Movie> =
        moviesRepository.searchMovies(query)
}
```

> **Deuda conocida:** unos casos de uso usan `operator fun invoke` y otros
> `fun invoke`. Para los nuevos, usa siempre **`suspend operator fun invoke`**.
> No cambies los existentes sin actualizar sus llamadas y tests.

## Estado de la UI

Dos estilos conviven, según la tecnología de la pantalla:

- **Views + ViewBinding** (`MainActivity`, `DetailActivity`): `LiveData<UiModel>` con
  una `sealed class UiModel` anidada en el ViewModel.

  ```kotlin
  sealed class UiModel {
      object Loading : UiModel()
      data class Content(val movies: List<Movie>) : UiModel()
      object Error : UiModel()
      data class Navigation(val movie: Movie) : UiModel()
  }
  ```

- **Compose** (`ChatActivity`): `StateFlow` expuestos como `val x: StateFlow<T>`
  respaldados por un `private val _x = MutableStateFlow(...)`.

Para pantallas nuevas: **Compose + StateFlow**. No mezcles ambos en una misma pantalla.

## Resultados y errores

En `:data`, todo lo que pueda fallar devuelve `ResultHandler<T>`:

```kotlin
suspend fun getMovieImages(apiKey: String, id: Int) = withContext(Dispatchers.IO) {
    resultHandlerOf { theMovieDb.service.listMoviesImagesAsync(id, apiKey)... }
}
```

Se consume con `onSuccess { } / onError { }`, nunca con `try/catch` en el ViewModel.

## Inyección de dependencias (Koin)

Todo se declara en `app/src/main/java/com/juanpineda/mymovies/di.kt`:

- `appModule` — singletons de infraestructura (BD, Retrofit, dispatcher, `apiKey`).
- `dataModule` — repositorios (`factory`). **Se reutiliza en los tests** (`testDi.kt`).
- `scopesModule` — `viewModel { }` + los casos de uso de esa pantalla como `scoped { }`.

Un caso de uso que use **más de una** pantalla va como `factory { }` fuera de los scopes.
Las cadenas con nombre usan `named("apiKey")`, `named("baseUrl")`.

## Corrutinas

- `Dispatchers.IO` se aplica en la capa de DataSource (`withContext(Dispatchers.IO)`),
  nunca en el repositorio ni en el caso de uso.
- El dispatcher de UI se **inyecta** (`single<CoroutineDispatcher> { Dispatchers.Main }`)
  para que los tests lo sustituyan por `Dispatchers.Unconfined`.
- Los ViewModel con Views usan `ScopedViewModel`/`Scope`; los de Compose usan
  `viewModelScope`.

## Estilo

- 4 espacios, sin tabuladores; límite blando de 100 columnas.
- Sin comodines en los imports salvo en Compose (`androidx.compose.foundation.layout.*`),
  donde ya es el estilo del proyecto.
- Preferir `data class` + `copy()` a mutación.
- Nada de `!!`. Nada de `println`. `android.util.Log` sólo en `:app` y **nunca** en un ViewModel.
- Textos de UI en `strings.xml`. Los textos del chat y los prompts, en una sola clase
  (ver [60-ai-guidelines.md](60-ai-guidelines.md)).

## Idioma

- Código, nombres y nombres de test: **inglés**.
- Textos de cara al usuario y prompts del modelo: **español**.
- Documentación del harness y mensajes de commit: **español**.
