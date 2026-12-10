---
description: Ejecuta la puerta de calidad del harness e interpreta el resultado
argument-hint: "[--fast] [--offline]"
---

Ejecuta la validación del harness:

```bash
bash tools/harness/validate.sh $ARGUMENTS
```

Usa la skill `validate` para interpretar los fallos.

Dame el resultado literal (PASS/FAIL), y si falla: qué regla o test concreto se rompe,
la causa y el siguiente paso.
