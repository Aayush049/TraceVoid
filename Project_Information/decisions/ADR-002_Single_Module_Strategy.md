# ADR-002: Single-Module Strategy with Strict Package Boundaries

- **Status:** Decided (`2026-11-25`)
- **Canonical Spec:** [02_Architecture_and_Stack.md](../02_Architecture_and_Stack.md#2-clean-architecture--package-boundaries)

## Decision
Use a **single `:app` Gradle module** with enforced package-level Clean Architecture (`core/`, `domain/`, `feature/`) rather than multi-module Gradle splitting.

## Context & Tradeoffs

| Factor | Single Module (Chosen) | Multi-Module |
| :--- | :--- | :--- |
| **Gradle config overhead** | 1 `build.gradle.kts` | 8–12 files needing plugin/dependency setup |
| **Hilt wiring complexity** | Standard `@HiltAndroidApp` | Requires `@EntryPoint` bridges across modules |
| **Build times** | Fast clean builds | Faster incremental builds, slower clean builds |
| **Refactoring friction** | Move a file | Move a file + update module dependency graph |
| **Boundary enforcement** | Package discipline + lint/detekt | Compile-time enforcement |

## Consequences
If the project later grows to multiple contributors, `core/`, `domain/`, and `feature/` can be extracted into Gradle modules mechanically without changing architecture.
