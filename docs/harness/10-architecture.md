# Arquitectura

MVVM + Clean Architecture en 4 capas, repartidas en 5 módulos Gradle
(`settings.gradle`: `:app`, `:data`, `:usecases`, `:domain`, `:testShared`).

## Grafo de dependencias

```
            ┌──────────────────────────────────────────┐
            │ :app  (Android)                          │
            │ UI, DI, Room, Retrofit, Firebase AI      │
            └───────────┬──────────────────────────────┘
                        │ implementation
            ┌───────────▼───────────┐
            │ :usecases  (Kotlin)   │  un caso de uso = una acción
            └───────────┬───────────┘
                        │
            ┌───────────▼───────────┐
            │ :data  (Kotlin)       │  repositorios + interfaces de DataSource
            └───────────┬───────────┘
                        │
            ┌───────────▼───────────┐
            │ :domain  (Kotlin)     │  data classes puras, cero dependencias
            └───────────────────────┘

:testShared  →  mocks compartidos; sólo lo consumen los sourceSets de test
```

Las flechas son la **única** dirección permitida. `tools/harness/check-architecture.sh`
las verifica.

## Reglas de dependencia (verificadas automáticamente)

| Módulo | Puede importar | Prohibido |
|---|---|---|
| `domain` | nada (sólo Kotlin stdlib) | `android.*`, `androidx.*`, `retrofit2.*`, `org.koin.*`, `com.google.*` |
| `data` | `com.juanpineda.domain`, coroutines | `android.*`, `androidx.*`, `retrofit2.*`, `androidx.room.*` |
| `usecases` | `com.juanpineda.domain`, `com.juanpineda.data` | `android.*`, `androidx.*`, SDKs |
| `app` | todo | — |

Reglas adicionales:

- Un `*ViewModel.kt` **no instancia SDKs** (`FirebaseAI.instance`, `Retrofit.Builder`,
  `Room.databaseBuilder`). Se inyectan por constructor vía Koin. Ver
  [60-ai-guidelines.md](60-ai-guidelines.md).
- Un `*ViewModel.kt` **no importa `android.util.Log`**: no es testeable en JVM y
  ensucia la capa. Si hace falta trazar, se hace en la implementación de la capa `data`.
- Todo archivo en `usecases/src/main` tiene su `*Test.kt` en `usecases/src/test`.

## Por qué `data` no conoce Android

`:data` define **interfaces** (`LocalDataSource`, `RemoteDataSource`,
`LocationDataSource`, `PermissionChecker`) y `:app` las implementa con Room, Retrofit
y Play Services. Así los repositorios y los casos de uso se testean en JVM pura,
sin emulador, en segundos.

| Interfaz (en `:data`) | Implementación (en `:app`) |
|---|---|
| `com.juanpineda.data.source.LocalDataSource` | `com.juanpineda.mymovies.data.database.RoomDataSource` |
| `com.juanpineda.data.source.RemoteDataSource` | `com.juanpineda.mymovies.data.server.TheMovieDbDataSource` |
| `com.juanpineda.data.source.LocationDataSource` | `com.juanpineda.mymovies.data.PlayServicesLocationDataSource` |
| `com.juanpineda.data.repository.PermissionChecker` | `com.juanpineda.mymovies.data.AndroidPermissionChecker` |

## Trazas de flujo reales

Úsalas como plantilla mental para una feature nueva.

**1. Listado de populares (`:app` → `:domain`)**

```
MainActivity
  └─ MainViewModel.onCoarsePermissionRequested()
       └─ GetPopularMovies()                        usecases/
            └─ MoviesRepository.getPopularMovies()  data/
                 ├─ LocalDataSource.isEmpty()
                 ├─ RemoteDataSource.getPopularMovies(apiKey, region)  → ResultHandler
                 ├─ LocalDataSource.saveMovies(...)
                 └─ LocalDataSource.getPopularMovies(): Flow<List<Movie>>
       └─ _model.value = UiModel.Content(movies) | UiModel.Error
```

**2. Marcar favorito desde el detalle**

```
DetailActivity → DetailViewModel.onFavoriteClicked()
  └─ ToggleMovieFavorite(id)
       └─ MoviesRepository.toggleMovieFavorite(id)
            └─ LocalDataSource.findById(id) → copy(favorite = !favorite) → update(it)
```

**3. Chat con IA (la feature más reciente)**

```
ChatActivity (Compose) → ChatViewModel.sendMessage(text)
  ├─ ChatIntentParser.parse(text)                   determinista, sin coste
  ├─ ChatAssistant.extractMovieName(text)           Gemini
  ├─ SearchMovies(nombre)                           datos reales de TMDB
  ├─ ChatAssistant.send(text + contexto TMDB)       Gemini
  └─ AddMovieToFavorites(movie)                     si la intención es ADD_FAVORITE
```

## Manejo de errores

`:data` no lanza excepciones hacia arriba: las envuelve en
`ResultHandler` (`SuccessResponse` / `ErrorResponse`) mediante `resultHandlerOf { }`.
Las capas superiores las consumen con `onSuccess { } / onError { }`.
Ver `data/src/main/java/com/juanpineda/data/result/`.
