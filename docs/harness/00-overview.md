# Harness de desarrollo — MyMovies

Un **harness** es la capa que rodea al agente de código: instrucciones, contexto,
herramientas, reglas, automatizaciones y validación. El modelo genera; el agente
ejecuta; el harness es lo que hace que el resultado sea **repetible** y **verificable**.

Su objetivo aquí es que un desarrollador pueda decir *"añade esta feature"* o
*"arregla este bug"* y el agente no tenga que adivinar dónde están las APIs, cómo se
llama cada cosa, qué capa toca, ni cómo se comprueba que funciona.

## Las cuatro piezas

| Pieza | Dónde | Responde a |
|---|---|---|
| **Contexto** | `docs/harness/*.md` | ¿Qué existe ya? ¿Cómo se llama? ¿Qué reglas hay? |
| **Herramientas** | `tools/harness/*.sh` | ¿Cómo compruebo el resultado? |
| **Flujos** | `.claude/skills/`, `.claude/commands/` | ¿En qué orden se hacen las cosas? |
| **Automatización** | `.claude/hooks/`, `.claude/agents/` | ¿Qué se verifica solo? |
| **Evals** | `tools/harness/evals/` | ¿Y quién verifica las reglas? |

## Mapa de documentos

| Documento | Para qué |
|---|---|
| [10-architecture.md](10-architecture.md) | Módulos, capas, reglas de dependencia y trazas de flujo reales |
| [20-conventions.md](20-conventions.md) | Nomenclatura, paquetes, patrones de código obligatorios |
| [30-api-catalog.md](30-api-catalog.md) | **Catálogo de APIs.** Léelo antes de crear nada nuevo |
| [40-testing.md](40-testing.md) | Pirámide de tests, patrones y comandos |
| [50-definition-of-done.md](50-definition-of-done.md) | Checklist de aceptación |
| [60-ai-guidelines.md](60-ai-guidelines.md) | Reglas para features con Gemini / Firebase AI |
| [70-portability.md](70-portability.md) | Cómo llevar este harness a otro proyecto |
| [templates/](templates/) | Plantillas de spec, caso de uso, test, ViewModel, ADR |
| [adr/](adr/) | Decisiones de arquitectura registradas |
| [evidence/](evidence/) | Evidencia de features construidas con el harness |

## Ciclo de trabajo

```
   petición                                            evidencia
      │                                                     ▲
      ▼                                                     │
  /feature ──► contexto ──► contrato ──► plan por capas ──► implementar
   /bugfix      (30-)       (Gherkin)      (10-, 20-)       (plantillas)
                                                              │
                                                              ▼
                              ◄── rojo ──  tools/harness/validate.sh
                                                              │ verde
                                                              ▼
                                                      arch-reviewer (50-)
```

Regla de oro: **nada se da por terminado sin `tools/harness/validate.sh` en verde.**

## Uso rápido

```bash
bash tools/harness/validate.sh            # arquitectura + tests de los 4 módulos
bash tools/harness/check-architecture.sh  # sólo reglas de capa (segundos)
bash tools/harness/new-usecase.sh Nombre  # scaffolding de caso de uso + test
bash tools/harness/env-check.sh           # diagnóstico del entorno (JDK, SDK)
bash tools/harness/evals/run-evals.sh     # eval de las propias reglas del linter
```

Desde Claude Code: `/feature`, `/bugfix`, `/validate`, `/harness-doctor`.
