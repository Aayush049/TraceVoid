# ADR-001: Project Naming & Identifiers

- **Status:** Decided (`2026-11-25`)
- **Canonical Spec:** [02_Architecture_and_Stack.md](../02_Architecture_and_Stack.md#1-canonical-project-identifiers)

## Decision
Use **TraceVoid** consistently across the application name, package namespace (`com.aayush.tracevoid`), and core Android component names (`TraceVoidApp`, `TraceVoidVpnService`, `TraceVoidDatabase`).

## Rationale
Consistent naming prevents drift across manifest declarations, Hilt entry points, Room database filenames, and documentation.
