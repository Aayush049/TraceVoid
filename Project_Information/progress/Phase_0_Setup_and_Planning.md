# Phase 0: Project Scaffold, Architecture & Documentation

- **Status:** Completed (`2026-12-04`)
- **Goal:** Establish Android project scaffold, lock architectural decisions, wire the full dependency/build baseline, and scaffold Clean Architecture packages ready for Phase 1.

---

## 1. Completed Deliverables

- **Android Project Initialized:**
  - Single `:app` Gradle module configured in [app/build.gradle.kts](../../app/build.gradle.kts) with `namespace = "com.aayush.tracevoid"`, `minSdk = 29`, `targetSdk = 37`, `compileSdk = 37`, and Jetpack Compose enabled.
  - Starter Android entry point and theme boilerplate present in `app/src/main/java/com/aayush/tracevoid/` (`MainActivity.kt`, `ui/theme/Color.kt`, `Theme.kt`, `Type.kt`).
- **Full Dependency & Build Baseline Wired:**
  - Updated [gradle/libs.versions.toml](../../gradle/libs.versions.toml), [build.gradle.kts](../../build.gradle.kts), and [app/build.gradle.kts](../../app/build.gradle.kts) with KSP (`2.3.6` for AGP `9.5.2` built-in Kotlin), Dagger Hilt (`2.60.1`), Room 3 (`3.0.3` + `androidx.room3` schema plugin), Jetpack DataStore (`1.3.0`), Compose Navigation (`2.10.2`), Kotlin Serialization (`1.11.0`), Coroutines (`1.9.0`), `core-splashscreen` (`1.2.0`), JUnit 5 (`5.13.3` via `useJUnitPlatform()`), MockK (`1.14.11`), and Turbine (`1.2.1`).
  - Migrated [ExampleUnitTest.kt](../../app/src/test/java/com/aayush/tracevoid/ExampleUnitTest.kt) to JUnit 5 (`org.junit.jupiter.api.Test`).
- **Clean Architecture Packages & Dispatcher Foundation:**
  - Created base Clean Architecture package directories under `app/src/main/java/com/aayush/tracevoid/` (`core/network/{vpn,parser,attribution,rules}`, `core/database/{entity,dao}`, `core/di`, `core/common`, `domain/{model,usecase}`, and `feature/{dashboard,applist,appdetail,logs}`).
  - Added [Dispatchers.kt](../../app/src/main/java/com/aayush/tracevoid/core/common/Dispatchers.kt) (`@Dispatcher` qualifier + `TraceVoidDispatchers`) and [CoroutineModule.kt](../../app/src/main/java/com/aayush/tracevoid/core/di/CoroutineModule.kt) (`Default`, `IO`, and single-lane `PacketLoop` dispatcher).
- **Architecture & Decisions Finalized (`ADR-001` – `ADR-007`):**
  - Project naming (`TraceVoid`), single-module Clean Architecture boundaries, DuckDuckGo Tracker Radar rule source, locked dependency target versions, defense-in-depth testing strategy, **Obsidian Telemetry** + **Void Convergence** UI/UX spec, and **local-only persistence without Firebase** ([ADR-007](../decisions/ADR-007_Local_Only_No_Firebase.md)).
- **Modular Documentation Created:**
  - Split monolithic specs into `Project_Information/01`–`07`, `decisions/ADR-001`–`007`, and `progress/` with a canonical ownership map in [README.md](../README.md).

---

## 2. Deviations / Notes

- **KSP Version for AGP 9.5.2:** Updated `ksp` from `2.2.10-1.0.30` to `2.3.6` because AGP 9.x uses built-in Kotlin and requires KSP `2.3.6+` (recorded in [ADR-004](../decisions/ADR-004_Dependency_Versions.md) and [02_Architecture_and_Stack.md](../02_Architecture_and_Stack.md)).
- **JUnit 5 Execution:** Configured unit tests natively via `testOptions.unitTests.all { it.useJUnitPlatform() }` without needing a third-party JUnit 5 Android Gradle plugin for host unit tests.

---

## 3. Verification

- Verified all relative documentation links across `Project_Information/` (`ALL_LINKS_VALID`).
- Executed `.\gradlew.bat testDebugUnitTest assembleDebug --console=plain`: `BUILD SUCCESSFUL` (KSP, Hilt aggregation, Kotlin compilation, JUnit 5 unit tests, and debug APK packaging all succeeded).
