# Implementation Roadmap

> **Module Responsibility:** Phased execution plan tracking build milestones from VPN tunnel setup through UI polish and verification.  
> **Live Progress Logs:** See [progress/README.md](./progress/README.md) for detailed phase completion records, modified files, and verification outputs.

---

## Phase 1: `VpnService` Foundation & Tunnel Loop (Week 1)
*Reference: [03_Network_and_Packet_Engine.md](./03_Network_and_Packet_Engine.md) · Progress Log: [Phase_1_Vpn_Foundation.md](./progress/Phase_1_Vpn_Foundation.md)*

- [x] Subclass `android.net.VpnService` as `TraceVoidVpnService`.
- [x] Configure `Builder.setSession()`, `addAddress("10.0.0.2", 32)`, and `addDnsServer("8.8.8.8")`.
- [x] Read raw bytes from `FileInputStream(fileDescriptor)` using direct `ByteBuffer` pooling.
- [x] Implement `VpnStateHolder` singleton for reactive `ON`/`OFF` state.

---

## Phase 2: Binary Packet Parsing & DNS Decoder (Week 2)
*Reference: [03_Network_and_Packet_Engine.md](./03_Network_and_Packet_Engine.md) · Progress Log: [Phase_2_Packet_and_Dns_Parser.md](./progress/Phase_2_Packet_and_Dns_Parser.md)*

- [x] Parse IPv4 headers: byte length, protocol byte (`17 = UDP`, `6 = TCP`), source/destination IPs.
- [x] Parse UDP header (source and destination ports).
- [x] Parse DNS query payload on Port 53 to extract the queried hostname (`QNAME`) and `QTYPE`.

---

## Phase 3: Rule Matching, App Attribution & Local Persistence (Week 3)
*References: [03_Network_and_Packet_Engine.md](./03_Network_and_Packet_Engine.md), [04_Data_Layer_and_Tracker_Rules.md](./04_Data_Layer_and_Tracker_Rules.md) · Progress Log: [Phase_3_Rules_Attribution_and_Room.md](./progress/Phase_3_Rules_Attribution_and_Room.md)*

- [x] Wire `SocketAttributor` (`API 29+`) to map socket tuples to installed application UIDs and labels.
- [x] Preprocess and bundle DuckDuckGo Tracker Radar (`trackerradar_domains.json`) into `assets/tracker_rules/`.
- [x] Load rules into `TraceVoidDatabase` (`Room 3`) and populate in-memory `DomainTrie` + `TrackerMatcher`.
- [x] Batch-insert `ConnectionLogEntity` events into Room via coroutine channels.

---

## Phase 4: Jetpack Compose UI, Splash & Testing (Week 4)
*References: [05_UI_and_Design_System.md](./05_UI_and_Design_System.md), [06_Testing_Strategy.md](./06_Testing_Strategy.md) · Progress Log: [Phase_4_UI_Splash_and_Testing.md](./progress/Phase_4_UI_Splash_and_Testing.md)*

- [x] Implement the **Obsidian Telemetry** theme (`Color.kt`, `Theme.kt`, `Type.kt` with tabular monospace) and `#080B10` dark splash theme (`themes.xml` + `core-splashscreen`).
- [x] Build the **"Void Convergence"** cold-start animated splash screen with seamless handoff to `DashboardScreen`.
- [x] Build `DashboardScreen` (Shield Status + Quiet Heartbeat indicator + live telemetry counters).
- [x] Build `AppListScreen`, `AppDetailScreen` (A–F privacy grades), and `LiveLogsScreen` (searchable packet stream).
- [x] Write JUnit 5 + MockK + Turbine tests covering `PacketParser`, `DnsDecoder`, `DomainTrie`, `TrackerMatcher`, DAOs, use cases, and ViewModels.
