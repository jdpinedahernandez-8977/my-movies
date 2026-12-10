# ADR-0002: App Check con un proveedor por variante de build

- **Fecha:** 2026-12-10
- **Estado:** aceptada

## Contexto

El chat dejó de funcionar en ejecución. El SDK devolvía primero
`ServerException: Firebase App Check token is invalid.` y, tras quitar el enforcement
en la consola, `Firebase AI Logic has been deactivated in this project. To resume
using Firebase AI Logic, you must enforce Firebase App Check`.

Es decir: **Google ha hecho App Check obligatorio para Firebase AI Logic**. No es una
recomendación que se pueda posponer; desactivar el enforcement apaga la API entera.
La consola del proyecto `mymovies-d751e` marcaba además 22 de 22 peticiones como
"no verificadas: solicitudes de clientes desactualizadas", con aplicación automática
programada.

El proyecto no tenía App Check por ninguna parte: era la Feature 5 pendiente de
`REQUIREMENTS.md`.

El proveedor de producción, Play Integrity, exige una instalación firmada y
distribuida por Play. En emulador y en los dispositivos de desarrollo nunca se cumple,
así que hace falta el proveedor de depuración. La forma habitual de elegir entre los
dos es `if (BuildConfig.DEBUG)`, pero aquí tiene dos problemas: `buildConfig` no está
activado en `app/build.gradle` (AGP 8 ya no lo genera por defecto) y, sobre todo,
una rama `if` obliga a que la clase `DebugAppCheckProviderFactory` esté en el
classpath de **todas** las variantes, incluida release.

## Decisión

Declarar `fun Application.initAppCheck()` dos veces, una por sourceSet de variante:

- `app/src/debug/java/com/juanpineda/mymovies/appCheck.kt` → `DebugAppCheckProviderFactory`
- `app/src/release/java/com/juanpineda/mymovies/appCheck.kt` → `PlayIntegrityAppCheckProviderFactory`

`MoviesApp.onCreate()` la llama antes de `initDI()`, sin saber cuál de las dos es.
La dependencia del proveedor de depuración se declara como `debugImplementation`.

El nombre en minúscula (`appCheck.kt`) sigue el precedente de `di.kt`, que también
expone una extensión de `Application` de arranque.

## Consecuencias

**A favor**

- El proveedor de depuración no puede acabar en el APK de release: no está en su
  classpath, lo garantiza Gradle y no una rama de código.
- No hace falta activar `buildFeatures.buildConfig`.
- Cada archivo lee de corrido, sin condicionales.

**En contra**

- La firma `initAppCheck()` está duplicada. Si cambia, hay que tocar dos archivos;
  el compilador avisa, porque `MoviesApp` no compilaría en una de las variantes.
- `compileReleaseKotlin` no se ejecuta en `validate.sh`, así que un error en la
  variante de release no lo detecta la puerta de calidad. Se compiló a mano en este
  cambio.

**Operativa que esto impone**

- El token de depuración se registra a mano en Firebase Console y **cambia en cada
  reinstalación** de la app. Es la causa más probable de que el chat vuelva a fallar
  en un equipo de desarrollo.
- El enforcement debe quedar **activado** en la consola. Desactivarlo no es un
  "modo permisivo": apaga la API.

## Alternativas descartadas

| Alternativa | Por qué no |
|---|---|
| `if (BuildConfig.DEBUG)` en un único archivo | Mete el proveedor de depuración en el classpath de release |
| `firebase-appcheck-debug` como `implementation` | Lo mismo, y además viaja en el APK publicado |
| Dejar el enforcement desactivado | Ya no es posible: Google desactiva la API |
| Inyectar el proveedor por Koin | App Check tiene que instalarse antes de que exista el grafo de Koin; añadir indirección no aporta testabilidad aquí |
