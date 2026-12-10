# Agents.md — punto de entrada del harness

**MyMovies**: app Android de películas sobre TMDB, arquitectura modular MVVM + Clean
Architecture en 4 capas, extendida con un chat de IA (Gemini vía Firebase AI).

Este archivo es un **índice**. El contexto real vive en [`docs/harness/`](docs/harness/),
versionado junto al código para que no se quede atrás.

---

## Antes de escribir código

| Lee | Para |
|---|---|
| [docs/harness/30-api-catalog.md](docs/harness/30-api-catalog.md) | **qué existe ya** — casos de uso, repositorio, endpoints TMDB, Room, Koin, Firebase AI |
| [docs/harness/10-architecture.md](docs/harness/10-architecture.md) | en qué capa va cada cosa y qué puede importar qué |
| [docs/harness/20-conventions.md](docs/harness/20-conventions.md) | cómo se nombra y se escribe aquí |
| [docs/harness/40-testing.md](docs/harness/40-testing.md) | patrones de test y comandos |
| [docs/harness/50-definition-of-done.md](docs/harness/50-definition-of-done.md) | cuándo algo está terminado |
| [docs/harness/60-ai-guidelines.md](docs/harness/60-ai-guidelines.md) | reglas para cualquier cosa que llame a un modelo |
| [docs/harness/70-portability.md](docs/harness/70-portability.md) | cómo llevar este harness a otro proyecto |

Arranque general: [docs/harness/00-overview.md](docs/harness/00-overview.md).

## Cómo comprobar el resultado

```bash
bash tools/harness/validate.sh          # entorno + arquitectura + tests  ← la puerta
bash tools/harness/validate.sh --fast   # sólo reglas de arquitectura
bash tools/harness/new-usecase.sh Nombre
bash tools/harness/evals/run-evals.sh   # eval de las reglas del propio arnés
```

**Nada se da por terminado sin `validate.sh` en PASS.**

Requiere **JDK 17** (AGP 8.5.2); `validate.sh` lo localiza solo.

## Flujos

| Comando | Skill | Para |
|---|---|---|
| `/feature <desc>` | `feature-vertical` | feature nueva, de dominio a UI |
| `/bugfix <desc>` | `bugfix` | corrección con test de regresión |
| `/validate` | `validate` | ejecutar e interpretar la puerta de calidad |
| `/harness-doctor` | — | diagnosticar el propio harness |

Subagentes en [`.claude/agents/`](.claude/agents/): `context-scout` (qué existe ya),
`android-implementer`, `test-author`, `arch-reviewer`.

Un hook (`.claude/hooks/arch-guard.sh`) avisa al editar un `.kt` que rompa una regla
de capa. Avisa, no bloquea.

---

## Mapa del repositorio

```
app/         Android: UI (Views + Compose), Room, Retrofit, Firebase AI, Koin
usecases/    casos de uso, Kotlin puro
data/        repositorios + interfaces de DataSource, Kotlin puro
domain/      modelos (Movie, MovieImage), sin dependencias
testShared/  mocks compartidos entre tests
docs/harness/  contexto del harness
tools/harness/ validación y scaffolding
.claude/     skills, subagentes, comandos y hooks
```

Dirección de dependencias permitida: `app → usecases → data → domain`. Nunca al revés.

## Stack

Kotlin 2.0.21 · AGP 8.5.2 · JDK 17 · minSdk 23 / targetSdk 34 ·
Koin 3.0.1 · Retrofit 2.9.0 · Room 2.6.1 · Coroutines + Flow ·
Views/ViewBinding + Compose 1.5.4 · Glide + Coil ·
JUnit 4 + Mockito (inline 5.2.0) + MockWebServer + Espresso ·
Firebase BoM 34.8.0 + `firebase-ai` (Gemini `gemini-2.5-flash-lite`)

Objetivo aún no implementado (`STACK.md`, `REQUIREMENTS.md`): RAG con Vertex AI Search,
deep links `mymovies://`, Firebase App Check, function calling hacia TMDB.

## Requisitos funcionales

Los escenarios Gherkin están en [REQUIREMENTS.md](REQUIREMENTS.md). Estado:

| # | Feature | Estado |
|---|---|---|
| 1 | Consultas sobre documentos privados (RAG) | pendiente |
| 2 | Chat con catálogo real de TMDB | implementado |
| 3 | Navegación asistida por deep link | parcial — navega con `Intent`, sin `mymovies://` |
| 4 | Acciones dentro de la app (`ADD_FAVORITE`) | implementado |
| 5 | Firebase App Check | pendiente |
