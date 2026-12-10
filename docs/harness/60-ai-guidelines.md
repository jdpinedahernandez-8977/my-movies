# Reglas para features con IA

Aplican a cualquier cosa que llame a un modelo (hoy Gemini vía Firebase AI).
Objetivo: features de IA **testeables, baratas y sin invenciones**.

## 1. El SDK no se instancia en un ViewModel

Mal (hace el ViewModel imposible de testear y lo ata a Firebase):

```kotlin
private val generativeModel = FirebaseAI.instance.generativeModel("gemini-2.5-flash-lite")
```

Bien:

```kotlin
class ChatViewModel(
    private val assistant: ChatAssistant,   // interfaz, inyectada por Koin
    ...
) : ViewModel()
```

La implementación (`FirebaseChatAssistant`) es el **único** sitio del repo que
importa `com.google.firebase.ai`. Lo verifica `check-architecture.sh`.

## 2. Datos reales antes que el modelo

El modelo redacta; **no** es la fuente de los datos. Antes de pedirle una respuesta
sobre películas, consulta TMDB (`SearchMovies`) y pásale los resultados como contexto.
Si no hay datos, el modelo debe decir que no lo sabe, no rellenar el hueco.

Esto es lo que impide las *hallucinations* del escenario 2 de `REQUIREMENTS.md`.

## 3. Lo determinista no se le pide al modelo

Clasificar "guarda esta película en favoritos" como `ADD_FAVORITE` es un `when` sobre
palabras clave: instantáneo, gratis, testeable y reproducible. Una llamada al modelo
para lo mismo cuesta tokens, latencia y puede dar resultados distintos ante la misma
entrada.

Regla: **primero el parser determinista; el modelo sólo para lo ambiguo.**
Ver `ChatIntentParser`.

## 4. Un prompt, un sitio

Todos los prompts viven en `ChatPrompts` (`app/.../ui/chat/`), como constantes con
nombre y un comentario de qué esperan de vuelta. Nunca interpolados dentro de la lógica.
Así se pueden revisar, versionar en el diff y probar.

## 5. Contratos de salida verificables

Si le pides al modelo un formato (`[VER_DETALLES:título]`, `NINGUNA`, JSON), entonces:

- el parseo vive en una función pura con tests;
- hay un camino de respaldo para cuando el modelo **no** respete el formato;
- la etiqueta de control nunca llega a la pantalla del usuario.

## 6. Toda llamada al modelo puede fallar

Red caída, cuota agotada, App Check rechazando. Cada llamada necesita:

- `try/catch` en la frontera (la implementación del asistente, no el ViewModel);
- un mensaje para el usuario en español y accionable, nunca el `e.message` crudo;
- que la app siga siendo usable sin IA.

## 7. Coste y latencia son requisitos

- Modelo por defecto: **`gemini-2.5-flash-lite`** (el más barato con calidad suficiente).
  Cambiarlo es una decisión que se documenta en un ADR.
- Una interacción de usuario = **una** llamada al modelo siempre que se pueda.
  Dos llamadas (extraer intención + responder) duplican coste y latencia: justifícalo.
- Sin bucles de reintento sin tope.

## 8. Privacidad

- No se envían al modelo datos personales, ubicación precisa ni identificadores de
  dispositivo. Sólo el texto que el usuario escribió y el contexto público de TMDB.
- No se registran prompts ni respuestas en logs de producción.
- Las claves de API nunca en el código fuente (ver deuda #1 en
  [50-definition-of-done.md](50-definition-of-done.md)).

## 9. Testeable sin red

Un test de una feature de IA **nunca** llama al modelo. Se prueba con un fake de
`ChatAssistant`. Si no puedes testear la feature sin red, el diseño está mal: saca
la lógica del SDK.

## 10. Lo que el usuario ve

- Estado de carga visible mientras se espera al modelo.
- Las acciones que modifican datos (añadir a favoritos, votar) se **confirman**
  explícitamente en el chat.
- Las respuestas del modelo se limpian de Markdown antes de pintarse en Compose
  (`stripMarkdown`).

---

## Pendiente del stack objetivo (`STACK.md`)

| Capacidad | Estado | Nota al implementarla |
|---|---|---|
| RAG con Vertex AI Search | no implementado | las respuestas deben citar el documento fuente |
| Function calling hacia TMDB | emulado a mano (buscar → inyectar contexto) | migrar a function calling reduce de 2 llamadas a 1 |
| Firebase App Check | no implementado | sin él la clave de Gemini es abusable |
| Deep links `mymovies://detail/{id}` | no implementado | hoy el chat navega con un `Intent` directo |
