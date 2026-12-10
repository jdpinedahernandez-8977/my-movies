# Evidencia 01 — ADD_FAVORITE desde el chat

Feature construida **usando el harness**, para validar que el ciclo
*pedir → construir → validar* se cierra. Corresponde a la Feature 4 de
[REQUIREMENTS.md](../../REQUIREMENTS.md).

- **Fecha:** 2026-12-09
- **Flujo usado:** skill `feature-vertical` (7 pasos)
- **Resultado:** `validate.sh` PASS · 59 tests, 0 fallos

---

## Petición

> "El usuario está viendo una recomendación en el chat y escribe *guarda esta película
> en mi lista de favoritos*. Gemini identifica la intención ADD_FAVORITE y el id, la app
> guarda el favorito y el chat lo confirma."

## Paso 0 — la línea base estaba rota

Antes de poder validar nada, `validate.sh` tuvo que poder ejecutarse. No podía:

```
> Task :usecases:test
10 tests completed, 10 failed

org.mockito.exceptions.base.MockitoException:
Mockito cannot mock this class: class com.juanpineda.data.repository.MoviesRepository.
Underlying exception : Could not modify all classes [class java.lang.Object, ...]
```

```
> Task :app:kaptDebugUnitTestKotlin FAILED
DetailIntegrationTests.java:23: error: cannot find symbol
public final class DetailIntegrationTests extends AutoCloseKoinTest {
                                                  ^  symbol: class AutoCloseKoinTest
```

| # | Causa | Arreglo |
|---|---|---|
| 1 | `mockito-inline 2.28.2` no instrumenta clases bajo JDK 17 | subir a `5.2.0` |
| 2 | `AutoCloseKoinTest` vive en `koin-test-junit4` desde Koin 3.x, y no estaba declarado | añadir `io.insert-koin:koin-test-junit4:3.0.1` |
| 3 | `androidTestLibs.koinTest` apuntaba al groupId antiguo `org.koin` | corregir a `io.insert-koin` |
| 4 | `FakeRemoteDataSource` no implementaba `searchMovies`, añadido al ampliar la interfaz | implementarlo en `testDi.kt` |

> Lección: el punto 4 es exactamente el fallo que el harness previene. La regla
> "método nuevo en un DataSource ⇒ interfaz + implementación + **fake**" está ahora en
> [30-api-catalog.md](../30-api-catalog.md) y en el checklist de la skill.

**Línea base tras el paso 0: 33 tests, 0 fallos.**

## Paso 1 — contexto

`context-scout` sobre [30-api-catalog.md](../30-api-catalog.md) encontró:

| Ya existía | Servía |
|---|---|
| `ToggleMovieFavorite` + `MoviesRepository.toggleMovieFavorite(id)` | **no** — invierte el flag y exige que la película ya esté en Room |
| `MoviesRepository.saveMovie(movie)` | sí, como pieza |
| `SearchMovies` | sí, sin cambios |
| `LocalDataSource.update/findById` | sí, sin cambios |

Trampa detectada en el catálogo: `MovieDao.insertMovies` usa `OnConflictStrategy.IGNORE`,
así que guardar una película ya existente **no** pisa su `favorite`. Eso es lo que hace
seguro guardar-y-luego-marcar.

Sin el catálogo, lo probable habría sido reutilizar `toggleMovieFavorite` y producir el
bug "pedirlo dos veces lo desmarca".

## Paso 2 — contrato

```gherkin
Feature: Ejecución de acciones dentro de la app

  Scenario: Agregar a favoritos una película recomendada
    Given el chat ha recomendado "Interstellar"
    When el usuario escribe "guárdala en mis favoritos"
    Then la app ejecuta AddMovieToFavorites con esa película
    And el chat confirma: Listo, he anadido "Interstellar" a tus favoritos.
    And no se realiza ninguna llamada al modelo

  Scenario: Sin película en contexto
    Given el chat no ha recomendado ninguna película
    When el usuario escribe "guárdala en favoritos"
    Then el chat pide que busque una primero
    And no se modifica la base de datos

  Scenario: Pregunta, no orden
    When el usuario escribe "¿cuál es tu película favorita?"
    Then se trata como conversación normal
```

## Paso 3 — plan por capas

| Capa | Cambio | Reutiliza |
|---|---|---|
| `domain` | — | `Movie` |
| `data` | `MoviesRepository.setMovieFavorite(movie, favorite)` | `saveMovies`, `findById`, `update` |
| `usecases` | `AddMovieToFavorites` | `MoviesRepository` |
| `app` | `ChatIntent` + `ChatIntentParser`, `ChatPrompts`, `ChatAssistant` + `FirebaseChatAssistant`, refactor de `ChatViewModel`, navegación a `ChatActivity` | `SearchMovies`, `SaveAndGetMovie` |
| `di.kt` | 4 registros nuevos | — |

El refactor de `ChatAssistant` no estaba en la petición: lo impuso la regla R4 del
harness (un ViewModel no instancia SDKs). Sin él, la feature no se podía testear.

## Paso 4 — el harness rechazó la primera versión

`check-architecture.sh` sobre el `ChatViewModel` tal como estaba: **20 violaciones**.

```
ChatViewModel.kt:36:  [R4-vm-sin-sdk]        FirebaseAI.instance.generativeModel(
ChatViewModel.kt:118: [R4-vm-sin-sdk]        FirebaseAI.instance.generativeModel(...)
ChatViewModel.kt:78:  [R5-vm-sin-log]        android.util.Log.d("ChatViewModel", ...)
  ... (14 más de R5)
ChatViewModel.kt:4:   [R6-vm-sin-navegacion] import android.content.Intent
ChatViewModel.kt:179: [R6-vm-sin-navegacion] context.startActivity(intent)
ChatViewModel.kt:7:   [R7-sdk-ia-aislado]    import com.google.firebase.ai.FirebaseAI
```

Y dos más, de `R8-usecase-sin-test`: `SearchMovies` y `SaveAndGetMovie` nunca habían
tenido test.

Este es el momento en que el harness hace su trabajo: convierte "deberías inyectar el
SDK" en un fallo con número de línea.

## Paso 5 — implementación

```
data/      MoviesRepository.setMovieFavorite()                       nuevo
usecases/  AddMovieToFavorites.kt                                    nuevo
app/       ui/chat/ChatPrompts.kt                                    nuevo
           ui/chat/ChatIntent.kt                                     nuevo
           ui/chat/ChatAssistant.kt                                  nuevo
           ui/chat/ChatViewModel.kt                                  reescrito
           ui/chat/ChatActivity.kt                                   navegación
           di.kt                                                     4 registros
```

Decisiones:

- **El parser de intenciones es determinista, no un prompt.** Exige una palabra de
  acción *y* una de destino, para no confundir "¿cuál es tu película favorita?" con
  "guárdala en favoritos". Coste cero, latencia cero, 5 tests.
- **El `ChatViewModel` ya no conoce Firebase.** Recibe `ChatAssistant`; la
  implementación es el único archivo que importa el SDK.
- **ADD_FAVORITE no llama al modelo.** Hay un test que lo verifica (`add favorite does
  not call the model`): es un requisito de coste, no un detalle.
- **Confirmación explícita.** `Listo, he anadido "X" a tus favoritos.`

## Paso 6 — validación

Antes (el `ChatViewModel` original, línea base ya reparada):

```
── 2/3  Reglas de arquitectura ──
  check-architecture: 22 violación(es) en 65 archivos
RESULTADO: FAIL — arquitectura
```

Después:

```
── 1/3  Entorno ──
  [ok]   JDK 17: .../corretto-17.0.14/Contents/Home
  [ok]   Android SDK: /Users/.../Library/Android/sdk
  [ok]   gradlew ejecutable

── 2/3  Reglas de arquitectura ──
  check-architecture: OK (74 archivos)

── 3/3  Tests ──
  [ok]   tests en verde
         59 tests ejecutados, 0 fallos

RESULTADO: PASS
```

`./gradlew :app:assembleDebug` → `BUILD SUCCESSFUL`.

### Tests añadidos: 26

| Módulo | Clase | Tests |
|---|---|---|
| `data` | `MoviesRepositoryTest` (+4) | guarda antes de marcar, marca, idempotencia, desmarcar |
| `usecases` | `AddMovieToFavoritesTest` | 3 |
| `usecases` | `SearchMoviesTest` *(deuda R8)* | 3 |
| `usecases` | `SaveAndGetMovieTest` *(deuda R8)* | 2 |
| `app` | `ChatIntentParserTest` | 5 |
| `app` | `ChatViewModelTest` | 9 |

Evolución: **10 fallos y 2 módulos que no compilaban → 33 verdes → 59 verdes.**

### Prueba negativa del harness

Inyectando `import android.content.Context` en `SearchMovies.kt`:

```
usecases/.../SearchMovies.kt:3: [R3-usecases-puro] un caso de uso sólo orquesta dominio y repositorios
RESULTADO: FAIL — arquitectura
```

El hook `arch-guard.sh` emite el mismo aviso al escribir el archivo. Revertido, vuelve a PASS.

## Verificación manual pendiente

Requiere dispositivo, red y Firebase:

1. Abrir el chat y escribir "qué sabes de Interstellar" → responde con datos de TMDb.
2. Escribir "guárdala en mis favoritos" → aparece la confirmación.
3. Volver a la lista principal → Interstellar aparece arriba (`ORDER BY favorite DESC`).
4. Repetir el paso 2 → sigue en favoritos (idempotente).
5. Reiniciar la app y escribir "guárdala en favoritos" sin buscar nada → pide buscar primero.

---

## Qué aportó el harness, medido

| Aporte | Evidencia |
|---|---|
| Evitó duplicar lógica | el catálogo mostró que `toggleMovieFavorite` no servía y por qué |
| Evitó un bug de diseño | `IGNORE` en `insertMovies` estaba documentado; sin eso, guardar habría podido pisar el flag |
| Forzó un diseño testeable | R4/R7 obligaron a extraer `ChatAssistant`; sin eso, 0 tests del chat |
| Descubrió deuda invisible | 10 tests en rojo y 2 módulos sin compilar que nadie veía |
| Cerró huecos de cobertura | R8 destapó dos casos de uso sin test |
| Dio un criterio único de "terminado" | `validate.sh`: PASS o no está hecho |

## Qué quedó fuera

- Deep links `mymovies://detail/{id}` (Feature 3): el chat navega con un `Intent` directo.
- RAG con Vertex AI Search (Feature 1) y Firebase App Check (Feature 5).
- *Function calling* hacia TMDB: la conversación normal sigue costando dos llamadas a
  Gemini. ADD_FAVORITE cuesta cero.
- La API key de TMDB sigue commiteada en `strings.xml` (deuda #1 de la DoD): rotarla es
  decisión del propietario del repositorio.
