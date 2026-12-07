# TraceVoid

> **Status:** In Active Development (`v1.0` targeting release in ~1 month)

**TraceVoid** is a rootless, on-device network sentry and background privacy auditor for Android (`API 29+`). It intercepts, decodes, and attributes outbound DNS and socket traffic per installed application in real time—without sending a single byte off the device.

## Core Privacy & Engineering Guarantees

- **Zero `INTERNET` Permission:** The user-facing app declares no `android.permission.INTERNET` and uses no Firebase or cloud analytics ([ADR-007](Project_Information/decisions/ADR-007_Local_Only_No_Firebase.md)), making external data exfiltration impossible.
- **Rootless Socket Attribution:** Uses `android.net.VpnService` (local loopback TUN interface) paired with `ConnectivityManager.getConnectionOwnerUid()` (`API 29+`) to map connections to package UIDs without root access.
- **Low-Latency Packet Engine:** Direct `ByteBuffer` pooling, binary IPv4/IPv6/UDP/DNS decoding, and an in-memory reverse prefix tree (`DomainTrie`) matching **50,000+ tracker rules in `< 0.8 ms`**.
- **Modern Native Stack:** Kotlin 2.x, Clean Architecture (`core/`, `domain/`, `feature/`), Dagger Hilt, Room 3 reactive `Flow`s, Jetpack DataStore, and Jetpack Compose (*Obsidian Telemetry* dark-first design system).

## Documentation & Architecture Specs

Full technical specifications, ADRs, and build logs live in [`Project_Information/`](Project_Information/README.md):

- [Documentation Hub](Project_Information/README.md) — Single source of truth index
- [Product Overview & Vision](Project_Information/01_Product_Overview.md) — Privacy guarantees and target constraints
- [Architecture & Tech Stack](Project_Information/02_Architecture_and_Stack.md) — Package boundaries and locked dependencies
- [Network & Packet Engine](Project_Information/03_Network_and_Packet_Engine.md) — `VpnService` loop, `PacketParser`, `SocketAttributor`, and `DomainTrie`
- [Data Layer & Tracker Rules](Project_Information/04_Data_Layer_and_Tracker_Rules.md) — Local-only Room 3 persistence and DuckDuckGo Tracker Radar pipeline
- [UI & Design System](Project_Information/05_UI_and_Design_System.md) — *Obsidian Telemetry* tokens and *Void Convergence* splash spec
- [Build Progress Tracker](Project_Information/progress/README.md) — Current implementation status across development phases
