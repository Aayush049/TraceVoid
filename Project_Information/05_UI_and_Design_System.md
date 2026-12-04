# UI/UX & Obsidian Telemetry Design System

> **Module Responsibility:** Canonical specification for `feature/` Compose screens, **Obsidian Telemetry** visual tokens, typography, motion, and the **"Void Convergence"** animated splash screen.  
> **Related ADR:** [ADR-006](./decisions/ADR-006_UI_Design_System.md)

---

## 1. Feature Screens & Navigation (`feature/`)

Navigation uses **Compose Navigation 2.10+** with type-safe Kotlin Serialization routes (`@Serializable`).

| Screen | Package | Responsibility |
| :--- | :--- | :--- |
| **`DashboardScreen`** | `feature/dashboard/` | Live VPN shield toggle, Quiet Heartbeat status indicator, and telemetry summary cards. |
| **`AppListScreen`** | `feature/applist/` | Installed apps ranked by tracker count and privacy grade (`A` to `F`). |
| **`AppDetailScreen`** | `feature/appdetail/` | Detailed outbound connection and tracker breakdown for a single application. |
| **`LiveLogsScreen`** | `feature/logs/` | Real-time searchable and filterable packet/DNS connection stream. |

---

## 2. Theme & Color Architecture (**Obsidian Telemetry**)

- **Default Mode:** Dark-first (**Obsidian Telemetry**); optional Light Mode counterpart (*Daylight Slate*) deferred to Settings.
- **Dynamic Color (`Material You`):** **Disabled (`dynamicColor = false`)** by default so wallpaper colors never clash with security semantics or dilute brand identity.
- **Border-First Surfaces:** `0.dp` card shadow elevation with `1.dp` hairline borders (`#242E3E`) for crisp separation on OLED dark backgrounds.

### Surface & Accent Tokens

| Token Role | Hex | Usage |
| :--- | :--- | :--- |
| `background` (The Void) | `#080B10` | Root scaffold, edge-to-edge canvas, splash background |
| `surfaceContainerLow` | `#0F141C` | Top/bottom bars, grouped containers |
| `surfaceContainer` | `#151B26` | Primary cards (Stats, App rows, Log items) |
| `surfaceContainerHigh` | `#1C2432` | Active chips, filters, sheets/dialogs |
| `outlineVariant` | `#242E3E` | `1.dp` card borders & dividers |
| `onSurface` / `onSurfaceVariant` | `#E6EDF5` / `#8B98AB` | Primary text / package & metadata text |
| `outline` | `#526075` | Quiet icons, timestamps, disabled states |
| `primary` (Telemetry Cyan) | `#22D3EE` | Active VPN shield accent, primary CTAs, active tabs |
| `primaryContainer` | `#0E3A47` | Subtle active pill/icon tint |
| `secondary` (Slate Ice) | `#60A5FA` | Informational charts & DNS/flow indicators |

### Locked Semantic Status Tokens (`ThreatLevel` & Privacy Grades)

| Meaning | Foreground | Badge Tint (12%–16% alpha) | Used For |
| :--- | :--- | :--- | :--- |
| **Safe / Clean (`A`, `B`)** | `#10B981` | `#10B981` @ 14% | Forwarded safe traffic, Grade A/B |
| **Suspicious / Warn (`C`)** | `#F59E0B` | `#F59E0B` @ 14% | `Social - Share`, `Embedded Content`, Grade C |
| **Blocked / Threat (`D`, `F`)** | `#F43F5E` | `#F43F5E` @ 14% | Sinkholed trackers, Grade D/F |
| **System / Neutral** | `#94A3B8` | `#94A3B8` @ 12% | `android.system` UID, `UDP`/`TCP`/`DNS` tags |

---

## 3. Typography & Shape Language

- **Dual-Voice Typography:** Clean geometric sans-serif (`Inter` / system sans) for headings and labels + **tabular monospace** (`JetBrains Mono` / `FontFamily.Monospace` with `fontFeatureSettings = "tnum"`) for domains, IPs, ports, timestamps, byte sizes, and `<0.8ms` metrics to eliminate horizontal jitter during live updates.
- **Shape Geometry:** `16.dp` hero cards, `12.dp` list items, `6.dp–8.dp` technical status/protocol pills.

---

## 4. Subtle Motion System (Battery-Conscious)

All motion uses damped `FastOutSlowInEasing` (`180ms–350ms`), avoids heavy blur/overdraw, and suspends infinite ticks when the screen is backgrounded or `vpnState == OFF`:

- **Quiet Heartbeat Shield (`DashboardScreen`):** `300ms` border/color morph on VPN toggle + subtle `2.4s` breathing live dot (and faint hairline pulse) while active.
- **Jitter-Free Metrics:** `animateIntAsState` (paired with `tnum`) for live counters; `400ms` `animateFloatAsState` bar fill on load.
- **Calm Packet Arrival (`LiveLogsScreen`):** `Modifier.animateItem()` row displacement, `600ms` fresh-hit Rose tint decay on newly blocked rows, and a smart `"Paused · N new"` pill when scrolled.
- **Tactile Micro-Feel:** `0.985f` subtle press detent on primary cards/shield toggle and `Modifier.animateContentSize()` row expansion.
- **Navigation Transitions:** `180ms` crossfade between top-level tabs; `240ms` fade + `8%` slide for `AppListScreen` → `AppDetailScreen`.

---

## 5. Custom Animated Splash Screen (**"Void Convergence"**)

- **Zero-Flash Handoff:** Configure `themes.xml` with `#080B10` window background and `androidx.core:core-splashscreen` to seamlessly hand off from the Android 12+ OS splash into the Compose splash overlay (cold start only; skipped on rotation/warm resume).
- **Animation Sequence (~1.15s total):**
  1. `0ms–450ms`: Geometric shield/void mark traces its `1.5.dp` `#22D3EE` outline via `PathMeasure`.
  2. `450ms–850ms`: Single faint hairline ring ripples outward (`0.25f → 0f` alpha) as the **TraceVoid** wordmark and `LOCAL NETWORK SENTRY` mono caption fade up `6.dp`.
  3. `850ms–1150ms`: `250ms` crossfade handoff directly into `DashboardScreen`.
