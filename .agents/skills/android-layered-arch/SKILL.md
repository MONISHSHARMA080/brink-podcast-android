---
name: android-layered-arch
description: Enforce official Android Layered Architecture (developer.android.com/topic/architecture & architecture-samples todoapp) with Metro DI, Ktor 3, Room, DataStore, Media3, and Navigation 3.
---

# Android Layered Architecture Guide (Brink Podcast)

## Core Principles
1. **Separation of Concerns**: Single `ComponentActivity` hosting Compose + Navigation 3. No durable state in Activities or Services.
2. **Single Source of Truth (SSOT)**: Room (`:core:database`) and DataStore Preferences are the local-first SSOT. Repositories expose `Flow`s from local storage; Ktor RSS refreshes upsert into Room.
3. **Unidirectional Data Flow (UDF)**: ViewModels expose `StateFlow<UiState>` (`SharingStarted.WhileSubscribed(5_000)`); Composables emit intent callbacks upward.
4. **Main-Safety**: Repositories and data sources inject `CoroutineDispatcher`s via Metro and switch dispatchers internally.
5. **No Pass-Through Use Cases**: Only introduce domain use cases when coordinating complex multi-repository business logic.

## Metro DI Rules
- Annotate application graph with `@DependencyGraph(AppScope::class)` implementing `ViewModelGraph`.
- Bind repository/service implementations with `@SingleIn(AppScope::class) @ContributesBinding(AppScope::class) @Inject`.
- Register ViewModels with `@ContributesIntoMap(AppScope::class) @ViewModelKey(MyViewModel::class) @Inject`.
- Provide `LocalMetroViewModelFactory` at root Compose tree and resolve ViewModels with `metroViewModel()`.
