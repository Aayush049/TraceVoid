# ADR-004: Locked Dependency Versions

- **Status:** Decided (`2026-11-25`)
- **Canonical Spec:** [02_Architecture_and_Stack.md](../02_Architecture_and_Stack.md#5-target-version-catalog-gradlelibsversionstoml)

## Decision
Lock target library and toolchain versions in `gradle/libs.versions.toml` to the November 2026 stable baseline (AGP `9.5.2`, Kotlin `2.2.10`, KSP `2.3.6`, Compose BOM `2026.02.01`, Room 3 `3.0.3`, Hilt `2.60.1`, Navigation `2.10.2`, `core-splashscreen` `1.2.0`, JUnit 5 `5.13.3`).

## Rationale
- AGP `9.5.2` uses built-in Kotlin (`2.2.10`), which requires KSP `2.3.6+` rather than legacy Kotlin-prefixed KSP artifacts.
- Room 3 (`androidx.room3`) provides a Kotlin-first API with reactive `Flow` emissions and requires KSP.
- Unit tests run on JUnit 5 Platform via `testOptions.unitTests.all { it.useJUnitPlatform() }`.
- Locking versions avoids unexpected transitive API breaks during initial feature delivery.
