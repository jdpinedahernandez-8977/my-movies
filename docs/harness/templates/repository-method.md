# Plantilla — método de repositorio

`data/src/main/java/com/juanpineda/data/repository/MoviesRepository.kt`

```kotlin
suspend fun <nombre>(<params>): <Retorno> {
    // 1. sólo datos locales      -> LocalDataSource
    // 2. sólo datos remotos      -> RemoteDataSource, devuelve ResultHandler<T>
    // 3. mixto (cache-first)     -> mira getPopularMovies() como referencia
}
```

Decisiones:

| Situación | Devuelve |
|---|---|
| sólo local, no puede fallar | el tipo directo (`Movie`, `List<Movie>`) |
| toca la red | `ResultHandler<T>` y que decida quien llama |
| operación de escritura | el objeto resultante, para que la UI se refresque |

Checklist:

- [ ] `Dispatchers.IO` lo pone el DataSource, no el repositorio.
- [ ] Se reutilizan los métodos existentes de DataSource si los hay.
- [ ] Si hace falta un método nuevo en un DataSource: interfaz + implementación en
      `:app` + **fake en `testDi.kt`**.
- [ ] Test en `data/src/test/.../MoviesRepositoryTest.kt`.
- [ ] Fila añadida a [30-api-catalog.md](../30-api-catalog.md).
