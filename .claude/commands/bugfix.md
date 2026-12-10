---
description: Corrige un bug con test de regresión siguiendo el flujo del harness
argument-hint: <descripción del bug>
---

Corrige este bug en MyMovies:

**$ARGUMENTS**

Usa la skill `bugfix`.

Recuerda el orden: reproducir → localizar la línea causante → **test rojo** →
arreglo mínimo → `bash tools/harness/validate.sh` en verde.

Enséñame la salida del test en rojo antes de arreglar nada.
