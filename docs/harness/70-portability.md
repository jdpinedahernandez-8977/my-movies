# Portabilidad: llevar este harness a otro proyecto

El harness está dividido a propósito en **genérico** (sirve tal cual) y
**específico** (hay que reescribirlo para el proyecto destino).

## Qué es genérico

Copiar sin cambios:

```
.claude/skills/feature-vertical/SKILL.md
.claude/skills/bugfix/SKILL.md
.claude/skills/validate/SKILL.md
.claude/commands/
.claude/agents/context-scout.md
.claude/agents/arch-reviewer.md
docs/harness/00-overview.md
docs/harness/50-definition-of-done.md     (ajusta la tabla de deuda)
docs/harness/templates/feature-spec.md
docs/harness/templates/adr.md
tools/harness/validate.sh                 (cambia la lista de tareas de test)
```

Lo que los hace genéricos es que hablan de *roles* ("el catálogo de APIs", "la puerta
de calidad"), no de Kotlin ni de Android.

## Qué hay que reescribir

| Archivo | Por qué |
|---|---|
| `docs/harness/10-architecture.md` | módulos y reglas de capa del proyecto |
| `docs/harness/20-conventions.md` | nomenclatura y patrones del lenguaje |
| `docs/harness/30-api-catalog.md` | el inventario; es siempre específico |
| `docs/harness/40-testing.md` | framework y comandos de test |
| `docs/harness/60-ai-guidelines.md` | sólo si el proyecto usa modelos |
| `tools/harness/check-architecture.sh` | las reglas son `grep` sobre imports concretos |
| `tools/harness/env-check.sh` | toolchain (JDK, SDK, Node, Python…) |
| `tools/harness/new-usecase.sh` | scaffolding del lenguaje |
| `.claude/agents/android-implementer.md`, `test-author.md` | stack concreto |
| `Agents.md` | índice de entrada |

## Procedimiento, 3 pasos

**1. Copiar el esqueleto**

```bash
cp -r origen/.claude destino/.claude
cp -r origen/docs/harness destino/docs/harness
cp -r origen/tools/harness destino/tools/harness
rm -rf destino/docs/harness/evidence/* destino/docs/harness/adr/*
```

**2. Rellenar el contexto, en este orden**

1. `10-architecture.md` — dibuja el grafo de módulos y fija las reglas de dependencia.
2. `30-api-catalog.md` — inventaría lo que ya existe. Es el documento que más ahorra:
   evita que el agente reimplemente lo que ya está.
3. `20-conventions.md` — extrae las convenciones del código **existente**, no de tus gustos.
4. `40-testing.md` — cómo se ejecutan los tests y con qué patrones.

**3. Hacer ejecutable la validación**

Adapta `check-architecture.sh` (una función por regla) y la lista de tareas de
`validate.sh`. **Hasta que `validate.sh` dé PASS sobre el proyecto limpio, el harness
no está instalado**: un agente no puede verificar su trabajo contra una línea base rota.

## Prueba de aceptación del harness portado

1. `bash tools/harness/validate.sh` → PASS sobre el código sin tocar.
2. Prueba negativa: introduce a propósito una violación de capa y comprueba que
   `check-architecture.sh` falla.
3. Pide `/feature` una funcionalidad pequeña y observa si el agente consulta el
   catálogo de APIs **antes** de escribir código. Si no lo hace, al catálogo le falta
   concreción o `SKILL.md` no lo referencia con suficiente fuerza.

## Lecciones aprendidas montándolo aquí

- **La validación es la pieza crítica.** Instrucciones sin forma de comprobarlas son
  sugerencias. Este repo tenía 10 tests en rojo y dos módulos que ni compilaban:
  hasta arreglarlo, ninguna regla era exigible.
- **El catálogo de APIs es lo que más rinde.** Es lo que evita el duplicado silencioso
  (`toggleMovieFavorite` existía; hacía falta un `setMovieFavorite` idempotente, y eso
  sólo se ve con el inventario delante).
- **Documenta la deuda en vez de arreglarla de paso.** Un harness que arregla todo lo
  que encuentra produce diffs imposibles de revisar.
- **Los hooks avisan, no bloquean.** Un guardia que bloquea con falsos positivos se
  desactiva a la semana.
