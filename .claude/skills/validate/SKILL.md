---
name: validate
description: Ejecuta la puerta de calidad del harness de MyMovies e interpreta los fallos. Úsalo cuando se pida validar, verificar, comprobar los tests o saber si un cambio está bien. También responde al comando /validate.
---

# Validación

```bash
bash tools/harness/validate.sh            # completo
bash tools/harness/validate.sh --fast     # sólo arquitectura, segundos
bash tools/harness/validate.sh --offline  # sin red
bash tools/harness/validate.sh --evals    # añade el eval de las propias reglas
```

Comprueba tres cosas: entorno (JDK 17 + Android SDK), reglas de arquitectura y los
tests de `:domain`, `:data`, `:usecases` y `:app`. Con `--evals` añade una cuarta:
el corpus de `tools/harness/evals/`, que verifica que las reglas del linter detectan
lo que dicen detectar sin disparar sobre código legítimo.

---

## Interpretar los fallos

### Entorno

| Mensaje | Causa | Arreglo |
|---|---|---|
| `No se encontró un JDK 17` | el JDK por defecto es más nuevo; AGP 8.5.2 exige 17 | `brew install --cask corretto17` |
| `Falta sdk.dir` | `local.properties` ausente (está en `.gitignore`) | `echo "sdk.dir=$HOME/Library/Android/sdk" > local.properties` |

### Arquitectura

Cada violación trae su código de regla. El catálogo está en
`docs/harness/10-architecture.md`.

| Regla | Qué significa | Arreglo típico |
|---|---|---|
| `R1-domain-puro` | `domain` importa un framework | saca ese tipo a `data` o `app` |
| `R2-data-sin-android` | `data` importa Android/Retrofit/Room | define una interfaz en `data`, impleméntala en `app` |
| `R3-usecases-puro` | un caso de uso conoce Android | pásale datos ya resueltos |
| `R4-vm-sin-sdk` | un ViewModel instancia un SDK | interfaz + inyección por Koin |
| `R5-vm-sin-log` | logging en el ViewModel | quítalo, o muévelo a la capa `data` |
| `R6-vm-sin-navegacion` | el ViewModel hace `startActivity` | emite un evento y navega desde la Activity |
| `R7-sdk-ia-aislado` | Firebase AI fuera de `ChatAssistant.kt` | mete la llamada detrás de la interfaz |
| `R8-usecase-sin-test` | caso de uso sin `*Test.kt` | `docs/harness/templates/usecase-test.kt.md` |

### Tests

El log completo queda en `/tmp/harness-tests.log`; los informes HTML en
`<módulo>/build/reports/tests/`.

| Síntoma | Causa habitual |
|---|---|
| `Mockito cannot mock this class` | `mockito-inline` < 5.x bajo JDK 17 |
| `cannot find symbol: class AutoCloseKoinTest` | falta `koin-test-junit4` |
| `object is not abstract and does not implement...` | se añadió un método a un DataSource y falta en el fake de `testDi.kt` |
| `Unresolved reference` en `:app` tras tocar `di.kt` | cambió la firma de un ViewModel y no su registro en Koin |

---

## Regla

Informa del resultado **literal**. PASS o FAIL, sin interpretaciones. Si falla, di qué
falla y cuál es el siguiente paso concreto; no des por buena una tarea con la puerta
en rojo.
