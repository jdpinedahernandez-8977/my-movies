# Testing

## Pirámide

| Nivel | Dónde | Qué prueba | Coste |
|---|---|---|---|
| Unitario (JVM) | `domain/`, `data/`, `usecases/src/test` | repositorios y casos de uso con mocks | segundos |
| Unitario de UI (JVM) | `app/src/test` | ViewModels con `InstantTaskExecutorRule` | segundos |
| Integración (JVM) | `app/src/test/.../*IntegrationTests.kt` | ViewModel + Koin + fakes, sin Android | segundos |
| UI instrumentado | `app/src/androidTest` | Espresso + MockWebServer | minutos, requiere dispositivo |

La puerta de calidad del harness (`validate.sh`) cubre los **tres primeros**. Los
instrumentados se ejecutan a mano cuando hay un emulador.

## Comandos

```bash
bash tools/harness/validate.sh          # todo lo que entra en la puerta de calidad

# módulos sueltos (recuerda fijar JDK 17)
export JAVA_HOME=$(/usr/libexec/java_home -v 17)
./gradlew :usecases:test
./gradlew :data:test
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedAndroidTest      # necesita emulador/dispositivo
```

Informes HTML en `<módulo>/build/reports/tests/`.

## Patrón: test de caso de uso

Mockito + `MockitoJUnitRunner`, `runBlocking`, nombres en backticks.

```kotlin
@RunWith(MockitoJUnitRunner::class)
class AddMovieToFavoritesTest {

    @Mock lateinit var moviesRepository: MoviesRepository

    private lateinit var addMovieToFavorites: AddMovieToFavorites

    @Before fun setUp() { addMovieToFavorites = AddMovieToFavorites(moviesRepository) }

    @Test
    fun `invoke marks the movie as favorite`() = runBlocking {
        val movie = mockedMovie.copy(id = 1)
        whenever(moviesRepository.setMovieFavorite(movie, true))
            .thenReturn(movie.copy(favorite = true))

        val result = addMovieToFavorites(movie)

        assertTrue(result.favorite)
    }
}
```

## Patrón: test de repositorio

Se mockean las **interfaces** de DataSource, nunca Room ni Retrofit.
Ver `data/src/test/.../MoviesRepositoryTest.kt`.

## Patrón: test de ViewModel con LiveData

```kotlin
@get:Rule val instantTaskExecutorRule = InstantTaskExecutorRule()
// dispatcher Dispatchers.Unconfined inyectado
```

Ver `app/src/test/.../MainViewModelTest.kt`.

## Patrón: test de integración con Koin

```kotlin
class MainIntegrationTests : AutoCloseKoinTest() {
    @Before fun setUp() { initMockedDi(module { /* overrides */ }) }
}
```

`initMockedDi` (en [testDi.kt](../../app/src/test/java/com/juanpineda/mymovies/testDi.kt))
reutiliza el `dataModule` real y sustituye los DataSource por fakes en memoria.

## Mocks y fakes

| Qué | Dónde | Cuándo |
|---|---|---|
| `mockedMovie`, `mockedMovieImage` | `:testShared` | cualquier módulo; copia con `.copy(id = 1)` |
| `FakeLocalDataSource`, `FakeRemoteDataSource`, … | `app/src/test/.../testDi.kt` | tests de integración |
| `@Mock` de Mockito | en el propio test | interfaces y clases finales (mockito-inline 5.x) |

**Al añadir un método a una interfaz de DataSource, actualiza su fake en `testDi.kt`**
o los tests del módulo `app` dejarán de compilar.

## Tests para código de IA

No se testea contra Gemini. Se testea:

- el clasificador determinista (`ChatIntentParser`): entradas afirmativas, negativas,
  mayúsculas y acentos;
- el ViewModel con un **fake** de `ChatAssistant` que devuelve respuestas fijas;
- el parseo de la respuesta del modelo (etiquetas tipo `[VER_DETALLES:...]`) con
  cadenas de ejemplo.

Un test que necesite red o `google-services.json` está mal planteado.

## Reglas

- Un test por comportamiento; el nombre describe el comportamiento, no el método.
- Sin `Thread.sleep`. Dispatchers inyectados, `Dispatchers.Unconfined` en test.
- Un bug corregido deja siempre un test de regresión que falla antes del arreglo.
- Todo caso de uso nuevo nace con su test (lo verifica `check-architecture.sh`).

## Eval del propio linter

Los tests prueban la aplicacion; los **evals** prueban las reglas del arnes.

```bash
bash tools/harness/evals/run-evals.sh          # tabla + metricas
bash tools/harness/evals/run-evals.sh --json   # ademas evals-report.json
bash tools/harness/validate.sh --evals         # integrado en la puerta
```

Cada caso de `tools/harness/evals/cases.tsv` clona el arbol de fuentes, inyecta una
mutacion conocida y comprueba que `check-architecture.sh` dispara exactamente la regla
esperada. Hay dos familias:

| Familia | Que mide | Por que importa |
|---|---|---|
| Positivos (`R*`) | sensibilidad: la regla detecta la violacion | una regla que no detecta nada da falsa confianza |
| Negativos (`N-*`) | especificidad: el codigo legitimo no dispara nada | los falsos positivos hacen que se desactive el guardia |

Un caso marcado `known-limitation` documenta un fallo conocido y aceptado: no rompe la
puerta, pero sale en el informe. Hoy hay uno: el analisis por `grep` no distingue codigo
de comentario, asi que mencionar `android.util.Log` dentro de un comentario en un
ViewModel dispara R5.

Al anadir una regla a `check-architecture.sh`, anade al corpus **al menos un caso
positivo y uno negativo**. Una regla sin eval no se puede defender.

## Versiones relevantes

`junit 4.13.1` · `mockito-inline 5.2.0` · `mockito-kotlin (nhaarman) 2.2.0` ·
`koin-test 3.0.1` + `koin-test-junit4 3.0.1` · `core-testing 2.1.0` · `mockwebserver 4.9.0`

> `mockito-inline` **debe** ser 5.x: la 2.28.2 no puede instrumentar clases bajo JDK 17
> y hace fallar todos los tests que mockean clases finales de Kotlin.
