# Data Layer & Tracker Rule Policy

> **Module Responsibility:** Canonical specification for local-only persistence (`core/database/`, Jetpack DataStore), bundled tracker rule ingestion, and domain category blocking policies.  
> **Related ADRs:** [ADR-003](./decisions/ADR-003_Tracker_Rule_Source.md), [ADR-007](./decisions/ADR-007_Local_Only_No_Firebase.md)

---

## 1. Local-Only Persistence Policy

- **No Cloud Backend / No Firebase:** TraceVoid does **not** use Firebase Auth, Cloud Firestore, Firebase Analytics, or Crashlytics. All telemetry logs, rule sets, and user preferences stay strictly on-device to preserve the zero-exfiltration guarantee.
- **Structured Logs & Rules:** Stored in **Room 3** (`TraceVoidDatabase`), emitting reactive `Flow<List<T>>` streams to `domain/` and `feature/`.
- **User Preferences:** Stored in **Jetpack DataStore** (e.g., VPN toggle preferences, theme mode, warn-category choices).
- **Batched Writes:** Packet events from the TUN loop are buffered via coroutine channels and batch-inserted into Room to protect battery life and avoid frame drops.

---

## 2. Room 3 Database Schema Blueprint

### `ConnectionLogEntity`

```kotlin
package com.aayush.tracevoid.core.database.entity

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(
    tableName = "connection_logs",
    indices = [
        Index(value = ["packageName"]),
        Index(value = ["timestamp"]),
        Index(value = ["isBlocked"])
    ]
)
data class ConnectionLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val packageName: String,
    val appName: String,
    val destinationIp: String,
    val destinationPort: Int,
    val domain: String?,               // e.g., "telemetry.sdk.com"
    val protocol: String,               // "UDP" or "TCP"
    val trackerCategory: String?,       // "Analytics", "Advertising", etc.
    val isBlocked: Boolean,
    val bytesTransferred: Int
)
```

### Additional Database Components (`core/database/`)
- **`TrackerRuleEntity`:** Pre-seeded tracker domain rules (`domain` -> `category`).
- **`ConnectionLogDao`:** Reactive `Flow` queries for live streams, per-app counts, search/filtering, and batch inserts.
- **`TrackerRuleDao`:** Fast bulk rule loading into `DomainTrie` and rule count queries.

---

## 3. Tracker Rule Ingestion Pipeline

**Primary Source:** **DuckDuckGo Tracker Radar** (~5,000 tracker entities mapping to ~50,000+ domains/subdomains across 24 categories), supplemented with curated EasyList domains.

### Asset Layout
```text
assets/
└── tracker_rules/
    ├── trackerradar_domains.json    # Pre-processed: {domain → category} flat map
    └── version.txt                  # Rule version for future update checking
```

### 3-Stage Pipeline
1. **Build-time preprocessing:** A Gradle task (or script) flattens per-domain Tracker Radar JSON files into a single `{domain: category}` map, filters out non-blocking categories (CDN, Online Payment, Federated Login), and outputs `trackerradar_domains.json`.
2. **First launch:** `RoomDatabase.Callback.onCreate()` reads the asset file and bulk-inserts rules into `TrackerRuleEntity`.
3. **Runtime:** On app start, all rules are loaded into the in-memory `DomainTrie` for $O(k)$ matching.

---

## 4. Category Classification Policy

### Categories Blocked (High-Risk Tracking Behavior)

| Category | Action | Rationale |
| :--- | :--- | :--- |
| Ad Motivated Tracking | BLOCK | Core privacy threat — cross-site profiling |
| Advertising | BLOCK | Ad delivery + beacons |
| Analytics | BLOCK | Telemetry & usage tracking |
| Session Replay | BLOCK | Records user interactions — severe privacy risk |
| Action Pixels | BLOCK | Conversion tracking pixels |
| Audience Measurement | BLOCK | Demographic profiling |
| Tag Manager | BLOCK | Dynamically injects multiple trackers |
| Third-Party Analytics Marketing | BLOCK | Marketing + lead profiling |
| Unknown High Risk Behavior | BLOCK | Suspicious unclassified domains |
| Malware | BLOCK | Malicious payloads |

### Categories Allowed or Warned (Functional / User Choice)

| Category | Action | Rationale |
| :--- | :--- | :--- |
| CDN | ALLOW | Static asset delivery — blocking breaks sites |
| Online Payment | ALLOW | Payment gateways must function |
| Federated Login / SSO | ALLOW | Login flows — blocking locks users out |
| Consent Management Platform | ALLOW | Cookie consent banners — required by law |
| Non-Tracking | ALLOW | Explicitly non-tracking infrastructure |
| Fraud Prevention | ALLOW | Security tooling — blocking weakens app security |
| Social - Share | WARN | Can break share functionality — user choice |
| Support Chat Widget | WARN | Useful but can track — user choice |
| Embedded Content | WARN | Videos/widgets — user choice |
