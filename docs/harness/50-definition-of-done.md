# Definition of Done

Una tarea está terminada cuando **todas** las casillas aplicables están marcadas.
Es lo que revisa el subagente `arch-reviewer`.

## 1. Contrato

- [ ] La feature o el bug está descrito como escenario(s) en estilo Gherkin
      (`Given / When / Then`), siguiendo `REQUIREMENTS.md`.
- [ ] Los criterios de aceptación son comprobables. Nada de "debe funcionar bien".
- [ ] Se dijo explícitamente qué queda **fuera** de alcance.

## 2. Arquitectura

- [ ] Cada cambio está en la capa que le corresponde ([10-architecture.md](10-architecture.md)).
- [ ] `bash tools/harness/check-architecture.sh` pasa sin violaciones.
- [ ] No se añadió lógica de negocio en una Activity o en un Composable.
- [ ] No se duplica nada que ya estuviera en [30-api-catalog.md](30-api-catalog.md).
- [ ] Toda dependencia nueva se inyecta por constructor y se declara en `di.kt`.

## 3. Código

- [ ] Cumple [20-conventions.md](20-conventions.md): nombres, paquetes, estilo.
- [ ] Sin `!!`, sin `println`, sin `android.util.Log` en ViewModels.
- [ ] Textos de usuario en `strings.xml`; prompts del modelo en `ChatPrompts`.
- [ ] Sin secretos nuevos en el código ni en el control de versiones.

## 4. Tests

- [ ] Cada caso de uso nuevo tiene su `*Test.kt`.
- [ ] Cada método público nuevo de repositorio tiene al menos un test.
- [ ] La lógica nueva del ViewModel se prueba con fakes, sin red.
- [ ] En un bugfix existe un test de regresión que **falla antes** del arreglo.
- [ ] Ningún test necesita red, emulador ni `google-services.json`.

## 5. Validación

- [ ] `bash tools/harness/validate.sh` termina en **PASS**.
- [ ] `./gradlew :app:assembleDebug` compila.
- [ ] Si la feature toca la UI, se indicaron los pasos de verificación manual.

## 6. Documentación

- [ ] [30-api-catalog.md](30-api-catalog.md) actualizado si cambió una firma pública.
- [ ] Decisión no obvia → un ADR en [adr/](adr/).
- [ ] Feature construida con el harness → una nota en [evidence/](evidence/).

## 7. Entrega

- [ ] El commit explica **el porqué**, no sólo el qué.
- [ ] El diff no mezcla la feature con refactors no relacionados.
- [ ] Lo que quedó sin hacer se dice de forma explícita.

---

## Deuda técnica registrada

Problemas conocidos. No los arregles "de paso": abórdalos en su propio cambio.

| # | Deuda | Impacto |
|---|---|---|
| 1 | La API key de TMDB está commiteada en `app/src/main/res/values/strings.xml` (y `api_key.xml` está en `.gitignore`, así que la protección está puesta en el sitio equivocado) | **Alto** — clave expuesta; rotarla es decisión del propietario |
| 2 | Los casos de uso alternan `operator fun invoke` y `fun invoke` | Bajo — inconsistencia de API |
| 3 | `RoomDataSource.findById` devuelve una `Movie` vacía en lugar de `null` cuando no existe | Medio — oculta el caso "no encontrado" |
| 4 | `MoviesRepository.searchMovies` se traga el `ErrorResponse` y devuelve lista vacía | Medio — la UI no distingue "sin resultados" de "fallo de red" |
| 5 | Deep links `mymovies://`, RAG con Vertex AI Search y App Check sin implementar | — pendientes de `REQUIREMENTS.md` |
