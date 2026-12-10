---
description: Diagnostica el estado del harness y señala lo que se ha desincronizado
---

Revisa la salud del harness de MyMovies e infórmame. No arregles nada todavía:
dime qué encuentras y propón el orden de arreglo.

1. **Entorno** — `bash tools/harness/env-check.sh`
2. **Puerta de calidad** — `bash tools/harness/validate.sh`
3. **Catálogo desincronizado** — contrasta `docs/harness/30-api-catalog.md` con el
   código real:
   - casos de uso en `usecases/src/main` vs. la tabla del catálogo
   - métodos públicos de `MoviesRepository` vs. su tabla
   - endpoints de `TheMovieDbService` vs. su tabla
   - registros de `di.kt` vs. el grafo de Koin documentado
4. **Cobertura de tests** — casos de uso sin `*Test.kt`, métodos de repositorio sin test
5. **Deuda** — ¿sigue vigente la tabla de `docs/harness/50-definition-of-done.md`?
6. **Piezas del harness** — que existan y sean coherentes entre sí:
   `.claude/skills/`, `.claude/agents/`, `.claude/commands/`, `.claude/hooks/`,
   `tools/harness/`, `docs/harness/`

Formato:

```
## Estado: SANO | DESINCRONIZADO | ROTO
## Hallazgos
<severidad> — <qué> — <dónde> — <arreglo propuesto>
## Orden de arreglo sugerido
```
