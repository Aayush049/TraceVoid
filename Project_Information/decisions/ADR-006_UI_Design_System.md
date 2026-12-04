# ADR-006: UI/UX Design — Obsidian Telemetry & Void Convergence

- **Status:** Decided (`2026-12-04`)
- **Canonical Spec:** [05_UI_and_Design_System.md](../05_UI_and_Design_System.md)

## Decision
Adopt the **Obsidian Telemetry** dark-first Material 3 design system (`dynamicColor = false`), border-first OLED surfaces (`0.dp` shadow + `1.dp` hairline borders), dual-voice typography with tabular monospace (`tnum`) metrics, battery-conscious subtle motion, and the **"Void Convergence"** cold-start animated splash screen.

## Rationale
- Disabling Material You dynamic colors ensures wallpaper palettes never collide with semantic threat/safety colors (`#10B981`, `#F59E0B`, `#F43F5E`).
- Tabular monospace prevents horizontal layout jitter during live packet stream updates.
- Damped, lifecycle-aware animations preserve the `<1.2%` 24-hour battery target.
