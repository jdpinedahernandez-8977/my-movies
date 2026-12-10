---
name: feature-vertical
description: Flujo completo para añadir una feature nueva a MyMovies, de dominio a UI, con validación y evidencia. Úsalo cuando se pida "añade", "implementa" o "crea" una funcionalidad. También responde al comando /feature.
---

# Feature vertical

Siete pasos. **No te saltes ninguno, y no avances con el anterior en rojo.**

---

## 1. Contexto — qué existe ya

Lee `docs/harness/30-api-catalog.md`. Después verifica contra el código real:

```bash
ls usecases/src/main/java/com/juanpineda/usecases/
sed -n '1,80p' data/src/main/java/com/juanpineda/data/repository/MoviesRepository.kt
sed -n '1,200p' app/src/main/java/com/juanpineda/mymovies/di.kt
```

Termina este paso sabiendo responder: **¿qué parte de esta feature ya está escrita?**

## 2. Contrato — qué significa "terminado"

Escribe la spec usando `docs/harness/templates/feature-spec.md`:
escenarios Gherkin, criterios de aceptación comprobables y qué queda fuera.

Si no puedes escribir un criterio comprobable, la feature está mal definida: pregunta
antes de seguir.

## 3. Plan por capas

Una tabla: capa → archivo → cambio. De dentro hacia fuera.

```
domain    (normalmente nada)
data      método de repositorio (+ DataSource si hace falta)
usecases  un caso de uso por acción
di.kt     registro
app       ViewModel y luego UI
tests     uno por artefacto nuevo
```

Marca explícitamente lo que **reutilizas** del catálogo. Enséñale la tabla al usuario
antes de escribir código si la feature toca más de dos capas.

## 4. Tests primero donde se pueda

Para la lógica pura (parsers, casos de uso, métodos de repositorio) escribe el test
antes. Debe fallar por la razón correcta: enséñalo en rojo.

## 5. Implementación

De dentro hacia fuera, compilando en cada paso.

```bash
bash tools/harness/new-usecase.sh <Nombre>   # scaffolding
```

Reglas vivas durante todo el paso:

- ninguna capa importa hacia fuera;
- un ViewModel no instancia SDKs, no loguea y no navega;
- método nuevo en un DataSource ⇒ interfaz + implementación en `:app` + **fake en `testDi.kt`**;
- toda dependencia nueva, en `di.kt`;
- si toca Gemini, aplica `docs/harness/60-ai-guidelines.md`.

## 6. Validación

```bash
bash tools/harness/validate.sh
```

PASS o no está hecho. Si falla, arregla y repite; no justifiques el rojo.

Añade la verificación manual si la feature toca la UI (pasos concretos en el dispositivo).

## 7. Evidencia y cierre

- Actualiza `docs/harness/30-api-catalog.md` si cambió alguna firma pública.
- Decisión no obvia ⇒ ADR en `docs/harness/adr/` (`templates/adr.md`).
- Escribe `docs/harness/evidence/<n>-<feature>.md`: spec, iteraciones, salida de
  `validate.sh` antes y después.
- Repasa `docs/harness/50-definition-of-done.md`.

---

## Informe final

```
## Qué se construyó
## Qué se reutilizó del catálogo
## Archivos tocados
## validate.sh
<resultado literal>
## Verificación manual
## Qué quedó fuera
```

Di explícitamente lo que no hiciste. Una feature a medias que se presenta como completa
es peor que una feature a medias.
