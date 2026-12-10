# My Movies


## walkthrough App

![](myMovies.gif)

## Desarrollo con agentes (harness)

Este repositorio incluye un harness de desarrollo aumentado: contexto, reglas y
validación para trabajar con agentes de código de forma reproducible.

- Punto de entrada: [Agents.md](Agents.md)
- Documentación: [docs/harness/](docs/harness/)
- Puerta de calidad: `bash tools/harness/validate.sh` (requiere JDK 17)

## Technical details

### Android Studio Artic Fox 2020.3.1 patch 3

Android Project MVVM Clean Architecture 4 Layers.

Relevant Tech implemented:

- Koin
- Coroutines
- LiveData
- Flow
- Mockito
- Glide
- Room
- Retrofit
- Gson

Complexity in order to demonstrate knowledge over architecture, decoupling and scalability capabilities

Aplication features:

- Android Permission Checker
- Database Room read, create and update favourites by ID Movie
- Unit Test, Integration Test and UI Test demonstration by layer

Relevant pattern:

- Repository 
- Singleton 
- Abstract Factory
- Adapter
- Observer
- Builder

App Description

The main view contains a scrolling list of movies filtered by location and favorite, managing errors with a remote data source.
The second view describes the movie selected in the list, added a detailed description to show more information, a list of images from the movie, favorite button interaction, and a rating bar with dialog confirmation.


## Author
Juan David Pineda Hernández