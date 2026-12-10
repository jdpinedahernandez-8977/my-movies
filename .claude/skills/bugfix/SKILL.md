---
name: bugfix
description: Flujo para corregir un bug en MyMovies con test de regresión. Úsalo cuando se reporte un fallo, un comportamiento incorrecto o una excepción. También responde al comando /bugfix.
---

# Bugfix

La regla del flujo: **un bug no está arreglado hasta que existe un test que fallaba
antes y pasa después.**

---

## 1. Reproducir

Antes de leer código, fija el comportamiento:

- qué se esperaba,
- qué ocurre,
- con qué entrada exacta.

Si el reporte no lo dice, pregunta. No adivines la entrada.

## 2. Localizar

```bash
bash tools/harness/validate.sh --fast     # ¿rompe alguna regla de arquitectura?
```

Usa `docs/harness/10-architecture.md` para seguir la traza de la capa afectada y
`30-api-catalog.md` para entender la firma implicada. Identifica **la línea** causante,
no la zona.

## 3. Test rojo

Escribe el test que reproduce el bug, en la capa donde está la causa (no en la UI si la
causa está en el repositorio). Ejecútalo y **enseña la salida en rojo**.

Este paso es el que impide "arreglar" algo que no estaba roto.

## 4. Arreglar

El cambio mínimo que pone el test en verde. Sin refactors de propina: si ves otra cosa
mal, anótala para después.

## 5. Verificar

```bash
bash tools/harness/validate.sh
```

El test nuevo en verde y **ningún test anterior en rojo**. Una regresión colateral
convierte el arreglo en un bug nuevo.

## 6. Cerrar

- ¿La misma causa puede estar en otro sitio? Dilo.
- ¿Es deuda estructural? Añádela a la tabla de `docs/harness/50-definition-of-done.md`.
- ¿La decisión fue discutible? ADR.

---

## Informe final

```
## Síntoma
## Causa raíz
`ruta:línea` — <por qué fallaba>
## Arreglo
## Test de regresión
`ruta` — rojo antes, verde después
## validate.sh
<resultado literal>
## Otros sitios con la misma causa
```
