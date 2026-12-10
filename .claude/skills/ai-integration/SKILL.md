---
name: ai-integration
description: Reglas y flujo para construir o modificar funcionalidad que llama a un modelo de lenguaje (Gemini vía Firebase AI) dentro de MyMovies. Úsalo cuando la tarea toque el chat, prompts, intenciones, RAG o function calling.
---

# Integración de IA

Lee `docs/harness/60-ai-guidelines.md` antes de escribir nada. Resumen operativo:

## Las cuatro decisiones, en orden

**1. ¿Hace falta el modelo?**
Si la tarea es determinista (clasificar una intención, extraer un id, validar un
formato), se resuelve con código: más rápido, gratis, testeable y reproducible.
El modelo es para el lenguaje ambiguo.

**2. ¿De dónde salen los datos?**
De TMDB, vía `SearchMovies` y el repositorio. El modelo **redacta**, no es la fuente.
Sin datos reales en el contexto, el modelo inventa.

**3. ¿Dónde vive la llamada?**
Detrás de `ChatAssistant`. `FirebaseChatAssistant` es el único archivo que puede
importar `com.google.firebase.ai`. El ViewModel recibe la interfaz por Koin.

**4. ¿Cómo se prueba sin red?**
Con un fake de `ChatAssistant`. Si no puedes, el diseño está mal.

## Checklist de implementación

- [ ] Prompt como constante con nombre en `ChatPrompts`, nunca inline.
- [ ] Si esperas un formato de salida (`[VER_DETALLES:x]`, `NINGUNA`, JSON):
      función pura de parseo + tests + camino de respaldo si el modelo no obedece.
- [ ] Las etiquetas de control no llegan nunca a la pantalla.
- [ ] `try/catch` en la implementación del asistente, no en el ViewModel.
- [ ] Mensaje de error en español y accionable; la app sigue usable sin IA.
- [ ] Indicador de carga mientras se espera.
- [ ] Las acciones que modifican datos se confirman explícitamente en el chat.
- [ ] Modelo `gemini-2.5-flash-lite` salvo ADR que diga otra cosa.
- [ ] Una interacción = una llamada al modelo, salvo justificación.
- [ ] Nada de datos personales, ubicación ni identificadores en el prompt.
- [ ] Ningún test llama al modelo.

## Flujo del chat hoy

```
ChatViewModel.sendMessage(text)
  ├─ ChatIntentParser.parse(text)           determinista, sin coste
  │    └─ AddFavorite  → AddMovieToFavorites(lastRecommendedMovie) → confirmación
  └─ Conversation
       ├─ ChatAssistant.extractMovieName(text)    Gemini (llamada 1)
       ├─ SearchMovies(nombre)                    TMDB: datos reales
       └─ ChatAssistant.send(text + contexto)     Gemini (llamada 2)
```

> Las dos llamadas a Gemini son deuda conocida: con *function calling* sería una.
> Documentado en `docs/harness/60-ai-guidelines.md`.

## Al terminar

```bash
bash tools/harness/validate.sh
```

`R7-sdk-ia-aislado` es la regla que más se rompe en este área.
