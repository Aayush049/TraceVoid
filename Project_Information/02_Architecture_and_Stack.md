# Architecture, Package Structure & Tech Stack

> **Module Responsibility:** Canonical reference for project naming, Clean Architecture layer boundaries, single-module package layout, locked technologies, and dependency versions.  
> **Related ADRs:** [ADR-001](./decisions/ADR-001_Project_Naming.md), [ADR-002](./decisions/ADR-002_Single_Module_Strategy.md), [ADR-004](./decisions/ADR-004_Dependency_Versions.md)

---

## 1. Canonical Project Identifiers

| Identifier | Value |
| :--- | :--- |
| **Project / App Name** | **TraceVoid** |
| **Package Name** | `com.aayush.tracevoid` |
| **Application Class** | `TraceVoidApp` (`@HiltAndroidApp`) |
| **VPN Service Class** | `TraceVoidVpnService` |
| **Database Class** | `TraceVoidDatabase` |

---

## 2. Clean Architecture & Package Boundaries

TraceVoid uses a **single `:app` module** with strict package-level Clean Architecture + MVI / Unidirectional Data Flow (UDF).

### Dependency Rules
```text
com.aayush.tracevoid/
├── core/        → Infrastructure (VPN, Room, DataStore, DI) — NO Android UI imports allowed
├── domain/      → Pure Kotlin models & use cases — ZERO Android framework imports
└── feature/     → Compose UI + ViewModels — depends on domain/, NEVER directly on core/
```

1. `domain/` imports **nothing** from `core/` or `feature/`.
2. `feature/` imports from `domain/` (models, use cases) and **never** directly from `core/`.
3. `core/` provides concrete implementations bound via Hilt; `feature/` only sees `domain/` abstractions.

---

## 3. Complete Project Package Tree

```text
com.aayush.tracevoid/
│
├── TraceVoidApp.kt                              # Application class with @HiltAndroidApp
│
├── core/
│   ├── network/                                 # Low-Level VPN & Network Stack
│   │   ├── vpn/
│   │   │   ├── TraceVoidVpnService.kt           # VpnService implementation & TUN loop
│   │   │   └── VpnStateHolder.kt                # Singleton managing VPN ON/OFF StateFlow
│   │   ├── parser/
│   │   │   ├── IpPacket.kt                      # IPv4/IPv6 header models
│   │   │   ├── UdpPacket.kt                     # UDP port and length models
│   │   │   ├── DnsPacket.kt                     # Decoded DNS query (QNAME, QTYPE)
│   │   │   └── PacketParser.kt                  # Direct ByteBuffer decoder
│   │   ├── attribution/
│   │   │   └── SocketAttributor.kt              # (IP, Port) -> Package UID -> App Name
│   │   └── rules/
│   │       ├── DomainTrie.kt                    # Reverse Prefix Tree for O(k) domain matching
│   │       └── TrackerMatcher.kt                # High-speed in-memory classifier
│   │
│   ├── database/                                # Room Database & Persistence
│   │   ├── TraceVoidDatabase.kt                 # RoomDatabase abstract class
│   │   ├── entity/
│   │   │   ├── ConnectionLogEntity.kt           # Logged socket connection
│   │   │   └── TrackerRuleEntity.kt             # Pre-seeded tracker domain rules
│   │   └── dao/
│   │       ├── ConnectionLogDao.kt              # Reactive Flow queries & batch inserts
│   │       └── TrackerRuleDao.kt                # Fast lookup & rule counts
│   │
│   ├── di/                                      # Dagger Hilt Modules
│   │   ├── DatabaseModule.kt                    # Provides Room DB & DAOs
│   │   ├── NetworkModule.kt                     # Provides PacketParser, Trie, Attributor
│   │   └── CoroutineModule.kt                   # Custom Dispatchers (Default, IO, PacketLoop)
│   │
│   └── common/
│       ├── Dispatchers.kt                       # Coroutine Dispatcher annotations
│       └── Extensions.kt
│
├── domain/                                      # Clean Architecture Business Layer
│   ├── model/
│   │   ├── ConnectionRecord.kt                  # Domain model for UI presentation
│   │   ├── AppPrivacyProfile.kt                 # App info, tracker count, privacy grade
│   │   └── ThreatLevel.kt                       # SAFE, SUSPICIOUS, BLOCKED
│   └── usecase/
│       ├── GetLiveConnectionsUseCase.kt
│       ├── CalculateAppPrivacyScoreUseCase.kt
│       ├── ToggleVpnStateUseCase.kt
│       └── SearchLogsUseCase.kt
│
└── feature/                                     # Jetpack Compose UI (MVI / MVVM)
    ├── dashboard/                               # Live status, shield toggle, stats cards
    │   ├── DashboardScreen.kt
    │   └── DashboardViewModel.kt
    ├── applist/                                 # Installed apps ranked by tracker count
    │   ├── AppListScreen.kt
    │   └── AppListViewModel.kt
    ├── appdetail/                               # Detailed network breakdown for a single app
    │   ├── AppDetailScreen.kt
    │   └── AppDetailViewModel.kt
    └── logs/                                    # Searchable & filterable packet stream
        ├── LiveLogsScreen.kt
        └── LiveLogsViewModel.kt
```

---

## 4. Locked Tech Stack

| Layer | Technology | Justification |
| :--- | :--- | :--- |
| **Language** | **Kotlin 2.x** | Modern idiomatic Kotlin, K2 compiler, coroutine contracts. |
| **Minimum SDK** | **API 29 (Android 10)** | Mandatory for `ConnectivityManager.getConnectionOwnerUid()`. |
| **Target SDK** | **API 35+ (Android 15+)** | Complies with latest foreground service types and battery policies. |
| **UI Framework** | **Jetpack Compose (Material 3)** | Declarative edge-to-edge UI using the Obsidian Telemetry design system. |
| **Navigation** | **Compose Navigation 2.10+** | Type-safe Kotlin Serialization routes (`@Serializable`). |
| **Dependency Injection** | **Dagger Hilt** | Industry-standard DI across `core/`, `domain/`, and `feature/`. |
| **Database** | **Room 3 Database** | Kotlin-first reactive data layer emitting continuous `Flow<List<T>>` updates. |
| **Preferences** | **Jetpack DataStore** | Asynchronous, type-safe local storage for user preferences. |
| **Core Networking** | **`android.net.VpnService`** | OS-level virtual TUN interface (`tun0`) capturing raw IP packets. |
| **Testing** | **JUnit 5 + MockK + Turbine** | Unit testing byte decoders and reactive `Flow` emissions. |

---

## 5. Target Version Catalog (`gradle/libs.versions.toml`)

```toml
[versions]
# Core
agp = "9.5.2"
kotlin = "2.2.10"
ksp = "2.3.6"                      # AGP 9 built-in Kotlin requires KSP >= 2.3.6

# AndroidX
composeBom = "2026.02.01"
coreKtx = "1.15.0"
coreSplashscreen = "1.2.0"
lifecycleRuntimeKtx = "2.9.0"
activityCompose = "1.10.0"
navigationCompose = "2.10.2"
datastorePreferences = "1.3.0"

# Room 3 (Kotlin-first rewrite)
room3 = "3.0.3"

# Dependency Injection
hilt = "2.60.1"
hiltNavigationCompose = "1.2.0"

# Kotlin Serialization
kotlinxSerializationJson = "1.11.0"

# Coroutines
kotlinxCoroutines = "1.9.0"

# Testing
junit5 = "5.13.3"
junit5AndroidPlugin = "1.10.0.0"
mockk = "1.14.11"
turbine = "1.2.1"
junit = "4.13.2"                     # Legacy — only for androidTest runner
junitVersion = "1.1.5"
espressoCore = "3.5.1"
```
