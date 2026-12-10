# Plantilla — caso de uso

`usecases/src/main/java/com/juanpineda/usecases/<Nombre>.kt`

```kotlin
package com.juanpineda.usecases

import com.juanpineda.data.repository.MoviesRepository
import com.juanpineda.domain.Movie

/**
 * <Una frase: qué acción representa y cuándo se usa.>
 */
class <Nombre>(private val moviesRepository: MoviesRepository) {
    suspend operator fun invoke(<params>): <Retorno> =
        moviesRepository.<metodo>(<params>)
}
```

Reglas:

- Una acción por clase. Si necesitas un `if` sobre dos flujos distintos, son dos casos de uso.
- Sin lógica de negocio: eso vive en el repositorio.
- Dependencias por constructor; registrar en `di.kt` (`scoped` si es de una pantalla,
  `factory` si lo comparten varias).
- Nace con su `<Nombre>Test.kt`.
