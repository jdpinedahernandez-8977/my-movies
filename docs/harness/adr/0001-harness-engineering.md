# ADR-0001: Harness de desarrollo aumentado para MyMovies

- **Fecha:** 2026-12-09
- **Estado:** aceptada

## Contexto

El repositorio documentaba su stack (`Agents.md`, `STACK.md`, `REQUIREMENTS.md`) pero
toda esa documentación era **descriptiva**: ningún texto era exigible ni comprobable.
Al pedirle a un agente una feature, tenía que deducir dónde estaba cada API, qué capa
tocar y cómo nombrar las cosas; y no había forma de comprobar el resultado.

Peor: la línea base estaba rota y nadie se había dado cuenta.

- 10 de 10 tests de `:usecases` fallaban — `mockito-inline 2.28.2` no instrumenta clases
  bajo JDK 17.
- `:app:testDebugUnitTest` ni compilaba: faltaba `searchMovies` en `FakeRemoteDataSource`
  (olvidado al ampliar `RemoteDataSource`) y faltaba `koin-test-junit4`, donde vive
  `AutoCloseKoinTest` desde Koin 3.x. `androidTestLibs` además apuntaba al groupId
  antiguo `org.koin`.
- `ChatViewModel` instanciaba `FirebaseAI` en un field initializer, lo que hacía
  imposible testear el chat sin red ni credenciales.

## Decisión

Montar un harness en tres capas, versionado con el código:

1. **Contexto** en `docs/harness/` — arquitectura, convenciones, catálogo de APIs,
   testing, DoD, reglas de IA, portabilidad, plantillas.
2. **Herramientas** en `tools/harness/` — `validate.sh` como puerta de calidad única,
   `check-architecture.sh` como linter de capas, `env-check.sh`, `new-usecase.sh`.
3. **Capa agéntica** en `.claude/` — skills (flujos), subagentes (roles), comandos
   y un hook que avisa de violaciones de capa al editar.

Y arreglar la línea base **antes** de nada: sin tests verdes, ninguna regla es exigible.

## Alternativas consideradas

| Opción | A favor | En contra | Por qué no |
|---|---|---|---|
| Sólo ampliar `Agents.md` | cero infraestructura | nada verificable; se desactualiza | reproduce el problema de partida |
| Todo dentro de `harness/` | se copia como unidad | `.claude/` no es opcional para Claude Code | se eligió el híbrido: `.claude/` + docs y tools versionados aparte |
| Hooks que bloquean la edición | máximo rigor | los falsos positivos hacen que se desactiven | los hooks avisan; `validate.sh` es quien decide |
| Pedirle al modelo que clasifique las intenciones del chat | menos código | coste, latencia y no determinismo | parser determinista primero, modelo para lo ambiguo |

## Consecuencias

**Positivas**

- Hay una sola respuesta a "¿cómo sé que esto está bien?": `tools/harness/validate.sh`.
- El catálogo de APIs evita duplicados (quedó demostrado: existía
  `toggleMovieFavorite`, pero el chat necesitaba un `setMovieFavorite` idempotente).
- Las reglas de capa son ejecutables, no aspiracionales.
- El harness es portable: `70-portability.md` separa lo genérico de lo específico.

**Negativas / coste asumido**

- Hay documentación que mantener. Mitigación: el DoD obliga a actualizar el catálogo
  en el mismo commit que cambia una firma.
- `check-architecture.sh` usa `grep` sobre imports, no un análisis real del AST: detecta
  las violaciones habituales, no todas.
- Subir `mockito-inline` a 5.x es un cambio transversal en todos los tests.

## Cómo se verifica

```bash
bash tools/harness/validate.sh      # debe terminar en PASS
```

Prueba negativa: añadir `import android.content.Context` a un archivo de `usecases/`
debe hacer fallar `check-architecture.sh`.
