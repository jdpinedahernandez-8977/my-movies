# Spec de feature — <Nombre>

> Rellénala **antes** de escribir código. Si no puedes completar "Criterios de
> aceptación", la feature no está lista para implementarse.

## Problema

Qué no puede hacer hoy el usuario, y por qué importa.

## Escenarios (Gherkin)

```gherkin
Feature: <nombre>

  Scenario: <caso principal>
    Given <estado inicial>
    When <acción del usuario>
    Then <resultado observable>
    And <efecto secundario comprobable>

  Scenario: <caso de error o borde>
    Given ...
    When ...
    Then ...
```

## Criterios de aceptación

- [ ] …
- [ ] …

## Capas afectadas

| Capa | Cambio | Archivos |
|---|---|---|
| `domain` | | |
| `data` | | |
| `usecases` | | |
| `app` | | |

## Reutilización

Qué sale de [30-api-catalog.md](../30-api-catalog.md) en lugar de escribirse nuevo:

- …

## Plan de tests

| Nivel | Test | Qué demuestra |
|---|---|---|
| | | |

## Fuera de alcance

- …

## Riesgos

| Riesgo | Mitigación |
|---|---|
| | |
