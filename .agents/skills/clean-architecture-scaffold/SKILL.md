---
name: clean-architecture-scaffold
description: Generates Clean Architecture package structures and boilerplate code aligned with Modern Android Development (MAD) standards.
---
# Clean Architecture Scaffold Generator

Guides or generates boilerplate code for feature modules while adhering to Modern Android Development architecture rules:

1. **Layering Architecture**
   - **UI Layer**: Composable + ViewModel (define `UiState` and `UiEvent` using `StateFlow`).
   - **Domain Layer**: Domain models and repository interfaces only. This project has **no UseCase layer** — a `@HiltViewModel` takes a repository through its constructor (see `GEMINI.md` 2절 and `docs/adr/0002-use-room-and-repository-pattern.en.md`); do not add one without a decision recorded in `docs/adr/`.
   - **Data Layer**: `Repository` (interface in `domain/repository`, implementation in `data/repository`) and `DataSource` (Room local data source; the Retrofit remote source is a `lab`-only stub).

2. **UI State Representation**
   - Structure UI states explicitly using Sealed Classes / Interfaces (`Success`, `Error`, `Loading`).

3. **Dependency Injection (Hilt)**
   - Apply standard Hilt setups with `@HiltViewModel`, `@Inject constructor()`, `@Module`, and `@InstallIn(SingletonComponent::class)`.
