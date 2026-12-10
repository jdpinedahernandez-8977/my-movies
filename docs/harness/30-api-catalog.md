# Catálogo de APIs

**Léelo antes de escribir código nuevo.** Casi todo lo que una feature necesita ya existe
aquí. Si añades o cambias una firma pública, actualiza este archivo en el mismo commit.

---

## 1. Modelos de dominio — `:domain`

`com.juanpineda.domain.Movie` · [Movie.kt](../../domain/src/main/java/com/juanpineda/domain/Movie.kt)

```kotlin
data class Movie(
    val id: Int, val title: String, val overview: String, val releaseDate: String,
    val posterPath: String, val backdropPath: String, val originalLanguage: String,
    val originalTitle: String, val popularity: Double, val voteAverage: Double,
    val favorite: Boolean, val adult: Boolean, val myVote: Float
)
```

`com.juanpineda.domain.MovieImage` · [MovieImage.kt](../../domain/src/main/java/com/juanpineda/domain/MovieImage.kt)
— `aspectRatio, filePath, height, voteAverage, voteCount, width`.

---

## 2. Casos de uso — `:usecases`

| Clase | Firma | Delega en |
|---|---|---|
| `GetPopularMovies` | `suspend operator fun invoke(): ResultHandler<Flow<List<Movie>>>` | `getPopularMovies()` |
| `FindMovieById` | `suspend fun invoke(id: Int): Movie` | `findById(id)` |
| `SearchMovies` | `suspend operator fun invoke(query: String): List<Movie>` | `searchMovies(query)` |
| `GetMovieImages` | `suspend fun invoke(id: Int): ResultHandler<List<MovieImage>>` | `getMovieImages(id)` |
| `ToggleMovieFavorite` | `suspend fun invoke(id: Int): Movie` | `toggleMovieFavorite(id)` |
| `AddMovieToFavorites` | `suspend operator fun invoke(movie: Movie): Movie` | `setMovieFavorite(movie, true)` |
| `RateMovie` | `suspend fun invoke(id: Int, vote: Float): Movie` | `rateMovie(id, vote)` |
| `SaveAndGetMovie` | `suspend operator fun invoke(movie: Movie): Movie` | `saveMovie` + `findById` |

Todos reciben `MoviesRepository` por constructor.

---

## 3. Repositorios — `:data`

### `com.juanpineda.data.repository.MoviesRepository`
[MoviesRepository.kt](../../data/src/main/java/com/juanpineda/data/repository/MoviesRepository.kt)
— constructor: `(LocalDataSource, RemoteDataSource, RegionRepository, apiKey: String)`

| Método | Devuelve | Notas |
|---|---|---|
| `getPopularMovies()` | `ResultHandler<Flow<List<Movie>>>` | cache-first: remoto sólo si la BD está vacía |
| `findById(id)` | `Movie` | nunca null; `RoomDataSource` devuelve un placeholder si no existe |
| `searchMovies(query)` | `List<Movie>` | remoto; lista vacía ante error (no propaga `ResultHandler`) |
| `getMovieImages(id)` | `ResultHandler<List<MovieImage>>` | sólo remoto |
| `toggleMovieFavorite(id)` | `Movie` | **invierte** el flag; requiere que exista en local |
| `setMovieFavorite(movie, favorite)` | `Movie` | **idempotente**; guarda primero si no existe. Úsalo desde el chat |
| `rateMovie(id, vote)` | `Movie` | |
| `saveMovie(movie)` | `Unit` | insert con `IGNORE`: no pisa una fila existente |

### `com.juanpineda.data.repository.RegionRepository`
`findLastRegion(): String` — usa `LocationDataSource` + `PermissionChecker`; `"US"` por defecto.

### Resultados — `com.juanpineda.data.result`
`ResultHandler<T>` sellado → `SuccessResponse<T>(data)` / `ErrorResponse(failure)`.
Helpers: `onSuccess { }`, `onError { }`, `resultHandlerOf { }`.
`Failure` (en `.result.error`) con `Failure.analyzeException(e)`.

### Interfaces de DataSource (impleméntalas en `:app`)

```kotlin
interface LocalDataSource {
    suspend fun isEmpty(): Boolean
    suspend fun saveMovies(movies: List<Movie>)
    suspend fun getPopularMovies(): Flow<List<Movie>>
    suspend fun findById(id: Int): Movie
    suspend fun update(movie: Movie)
}

interface RemoteDataSource {
    suspend fun getPopularMovies(apiKey: String, region: String): ResultHandler<List<Movie>>
    suspend fun getMovieImages(apiKey: String, movieId: Int): ResultHandler<List<MovieImage>>
    suspend fun searchMovies(apiKey: String, query: String): ResultHandler<List<Movie>>
}
```

> Añadir un método a `RemoteDataSource`/`LocalDataSource` obliga a tocar **tres** sitios:
> la interfaz, `TheMovieDbDataSource`/`RoomDataSource` y los fakes de
> [testDi.kt](../../app/src/test/java/com/juanpineda/mymovies/testDi.kt). Olvidar el tercero
> rompe la compilación de los tests del módulo `app`.

---

## 4. API remota: TMDB

Base: `https://api.themoviedb.org/3/` · imágenes: `https://image.tmdb.org/t/p/w780/` y `.../w185/`
(`app/src/main/java/com/juanpineda/mymovies/data/server/NetworkConstants.kt`).

`TheMovieDbService` (Retrofit):

| Endpoint | Método |
|---|---|
| `GET discover/movie?sort_by=popularity.desc` | `listPopularMoviesAsync(apiKey, region): MovieDbResult` |
| `GET movie/{movieId}/images` | `listMoviesImagesAsync(movieId, apiKey): TheMovieDbImagesResult` |
| `GET search/movie` | `searchMoviesAsync(apiKey, query, language = "es"): MovieDbResult` |
| `GET movie/{movieId}` | `getMovieDetailsAsync(movieId, apiKey, language = "es"): TheMovieDbMovie` |

El cliente se construye en `TheMovieDb(baseUrl)`; los DTO se convierten con
`toDomainMovie()` en `com.juanpineda.mymovies.data.datamappers`.

**Nunca llames a TMDB desde un ViewModel.** La cadena es
ViewModel → caso de uso → repositorio → `RemoteDataSource`.

---

## 5. Persistencia: Room

`MovieDatabase.build(context)` → `MovieDao`:

| Consulta | Firma |
|---|---|
| `SELECT * FROM Movie ORDER BY favorite DESC` | `getAll(): Flow<List<Movie>>` |
| `SELECT * FROM Movie WHERE id = :id` | `findById(id): Movie?` |
| `SELECT COUNT(id) FROM Movie` | `movieCount(): Int` |
| insert `OnConflictStrategy.IGNORE` | `insertMovies(movies: List<Movie>)` |
| `@Update` | `updateMovie(movie: Movie)` |

La entidad `com.juanpineda.mymovies.data.database.Movie` refleja la del dominio;
se convierte con `toRoomMovie()` / `toDomainMovie()`.

> `insertMovies` usa **IGNORE**: insertar una película ya existente **no** pisa
> `favorite` ni `myVote`. De ahí que `setMovieFavorite` sea seguro.

---

## 6. IA: Firebase AI (Gemini)

Dependencias: `firebase-bom:34.8.0` + `com.google.firebase:firebase-ai`.
Config en `app/google-services.json`. Modelo en uso: **`gemini-2.5-flash-lite`**.

Acceso **únicamente** a través de la interfaz, nunca el SDK directo:

```kotlin
// app/src/main/java/com/juanpineda/mymovies/ui/chat/ChatAssistant.kt
interface ChatAssistant {
    suspend fun primeSession()                       // envía el system prompt
    suspend fun send(message: String): String        // turno de conversación
    suspend fun extractMovieName(text: String): String  // "" si no hay intención de búsqueda
}
```

| Implementación | Para |
|---|---|
| `FirebaseChatAssistant` | producción; encapsula `FirebaseAI.instance.generativeModel(...)` |
| un *fake* en el test | tests unitarios, sin red ni credenciales |

Los prompts viven en `ChatPrompts` (mismo paquete), **no** inline en el ViewModel.
Reglas completas en [60-ai-guidelines.md](60-ai-guidelines.md).

### App Check (obligatorio)

Firebase AI Logic **sólo responde con App Check exigido**: si se desactiva el
enforcement en la consola, Google desactiva la API entera y el SDK devuelve
`ServerException: Firebase AI Logic has been deactivated in this project`.

```kotlin
// app/src/{debug,release}/java/com/juanpineda/mymovies/appCheck.kt
fun Application.initAppCheck()   // la llama MoviesApp.onCreate() antes de initDI()
```

Hay una versión por variante, para que el proveedor de depuración no viaje en release:

| Variante | Proveedor | Dependencia |
|---|---|---|
| `debug` | `DebugAppCheckProviderFactory` | `debugImplementation firebase-appcheck-debug` |
| `release` | `PlayIntegrityAppCheckProviderFactory` | `implementation firebase-appcheck-playintegrity` |

El token de depuración lo imprime el SDK en Logcat en el primer arranque y hay que
registrarlo en Firebase Console → App Check → app Android → *Gestionar tokens de
depuración*. **Cambia en cada reinstalación.** No se commitea.

### Intenciones del chat

`ChatIntentParser.parse(text): ChatIntent` — clasificador **determinista**
(`ChatIntent.AddFavorite` / `ChatIntent.Conversation`). Sin red, sin coste, testeable.
Añade palabras clave aquí antes de pensar en pedírselo al modelo.

---

## 7. Grafo de Koin — `di.kt`

```
appModule     named("apiKey") → R.string.api_key
              named("baseUrl") → BASE_URL
              MovieDatabase (single) · TheMovieDb (single)
              LocalDataSource → RoomDataSource            (factory)
              RemoteDataSource → TheMovieDbDataSource     (factory)
              LocationDataSource → PlayServicesLocationDataSource
              PermissionChecker → AndroidPermissionChecker
              CoroutineDispatcher → Dispatchers.Main      (single)

dataModule    RegionRepository · MoviesRepository          (factory)

scopesModule  scope<MainActivity>   : MainViewModel, GetPopularMovies
              scope<DetailActivity> : DetailViewModel(id), FindMovieById,
                                      ToggleMovieFavorite, RateMovie, GetMovieImages
              global                : ChatAssistant → FirebaseChatAssistant (single)
                                      ChatViewModel, SearchMovies,
                                      AddMovieToFavorites, SaveAndGetMovie
```

`testDi.kt` reutiliza `dataModule` y sustituye `appModule` por fakes.

---

## 8. Entradas de la app

| Pantalla | Clase | Lanzamiento |
|---|---|---|
| Listado | `ui.main.MainActivity` | LAUNCHER |
| Detalle | `ui.detail.DetailActivity` | extra `DetailActivity.MOVIE` = `Int` (id) |
| Chat | `ui.chat.ChatActivity` | exportada |

Deep links `mymovies://detail/{id}` **todavía no están implementados**
(`REQUIREMENTS.md`, Feature 3). Hoy el chat navega emitiendo
`ChatViewModel.navigateToMovie` y la Activity lanza el `Intent`.
