# TraceVoid Documentation Hub

> **Single Source of Truth Index** — Every document in `Project_Information/` owns a distinct responsibility. Update the canonical owner listed below instead of duplicating specs across files.

---

## Module Ownership Map

| Document | Responsibility | Owns |
| :--- | :--- | :--- |
| [01_Product_Overview.md](./01_Product_Overview.md) | **What & Why** | Product vision, zero-exfiltration privacy guarantee, portfolio value, resume bullets |
| [02_Architecture_and_Stack.md](./02_Architecture_and_Stack.md) | **Structure & Tooling** | Naming conventions, single-module Clean Architecture boundaries, package tree, locked tech stack & `libs.versions.toml` versions |
| [03_Network_and_Packet_Engine.md](./03_Network_and_Packet_Engine.md) | **Core Packet Engine** | `VpnService` TUN loop, packet flow diagram, binary `PacketParser`/`DnsDecoder`, `SocketAttributor` (`API 29+`), `DomainTrie` blueprint |
| [04_Data_Layer_and_Tracker_Rules.md](./04_Data_Layer_and_Tracker_Rules.md) | **Storage & Rules** | Local-only persistence policy (no Firebase/cloud), Room 3 schemas & DAOs, DataStore, DuckDuckGo Tracker Radar pipeline & category policy |
| [05_UI_and_Design_System.md](./05_UI_and_Design_System.md) | **Presentation & UX** | Feature screens (`feature/`), Obsidian Telemetry theme tokens, typography, motion system, Void Convergence splash spec |
| [06_Testing_Strategy.md](./06_Testing_Strategy.md) | **Quality & Security QA** | Testing pyramid, component test matrix, mandatory malformed-packet/security edge cases, test naming conventions |
| [07_Implementation_Roadmap.md](./07_Implementation_Roadmap.md) | **Execution Plan** | Phased build roadmap (Phases 1–4) linking to each module specification |
| [08_Git_Workflow_and_Rules.md](./08_Git_Workflow_and_Rules.md) | **Git & Commit Rules** | Branching model, Conventional Commits, strict no-AI-marker authorship policy, pre-merge gates, and repo hygiene |
| [progress/](./progress/README.md) | **Build Progress Logs** | Phase-by-phase completion logs, modified files, test results, and deviations |
| [decisions/](./decisions/) | **Why (ADRs)** | Immutable Architecture Decision Records (`ADR-001` to `ADR-007`) capturing rationale and rejected alternatives |

---

## Architecture Decision Records (ADRs)

| ID | Topic | Status | Date | File |
| :--- | :--- | :--- | :--- | :--- |
| ADR-001 | Project Naming & Identifiers | Decided | 2026-11-25 | [ADR-001_Project_Naming.md](./decisions/ADR-001_Project_Naming.md) |
| ADR-002 | Single-Module Package Strategy | Decided | 2026-11-25 | [ADR-002_Single_Module_Strategy.md](./decisions/ADR-002_Single_Module_Strategy.md) |
| ADR-003 | Tracker Rule Source (DuckDuckGo Radar) | Decided | 2026-11-25 | [ADR-003_Tracker_Rule_Source.md](./decisions/ADR-003_Tracker_Rule_Source.md) |
| ADR-004 | Locked Dependency Versions | Decided | 2026-11-25 | [ADR-004_Dependency_Versions.md](./decisions/ADR-004_Dependency_Versions.md) |
| ADR-005 | Defense-in-Depth Testing Strategy | Decided | 2026-11-25 | [ADR-005_Testing_Strategy.md](./decisions/ADR-005_Testing_Strategy.md) |
| ADR-006 | UI/UX Design System (Obsidian Telemetry) | Decided | 2026-12-04 | [ADR-006_UI_Design_System.md](./decisions/ADR-006_UI_Design_System.md) |
| ADR-007 | Local-Only Persistence (No Firebase/Cloud) | Decided | 2026-12-04 | [ADR-007_Local_Only_No_Firebase.md](./decisions/ADR-007_Local_Only_No_Firebase.md) |

---

## Quick Reading Order for Contributors & Agents

1. Start with [01_Product_Overview.md](./01_Product_Overview.md) to understand the zero-exfiltration constraints.
2. Read [02_Architecture_and_Stack.md](./02_Architecture_and_Stack.md) before creating packages or adding dependencies.
3. Consult the domain-specific module (`03`–`06`) for the area you are modifying.
4. Check [decisions/](./decisions/) before proposing any structural, dependency, or backend changes.
