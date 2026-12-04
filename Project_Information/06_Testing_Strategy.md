# Testing & Verification Strategy

> **Module Responsibility:** Canonical specification for unit, integration, and UI testing across `test/` and `androidTest/`, including mandatory security/malformed-packet edge cases.  
> **Related ADR:** [ADR-005](./decisions/ADR-005_Testing_Strategy.md)

---

## 1. Defense-in-Depth Testing Pyramid

```text
                    ┌─────────────────────┐
                    │   E2E / Manual QA   │  ← VPN toggle, real device traffic
                    │     (Selective)      │
                    ├─────────────────────┤
                    │  Integration Tests  │  ← Room DAOs, Hilt modules,
                    │   (androidTest/)    │    VPN state flows
                    ├─────────────────────┤
                    │                     │
                    │    Unit Tests       │  ← Packet parser, DNS decoder,
                    │    (test/)          │    DomainTrie, SocketAttributor,
                    │   HEAVIEST LAYER    │    Use cases, ViewModels
                    │                     │
                    └─────────────────────┘
```

---

## 2. Component Test Matrix

| Component | Test Type | Framework | Priority | Why |
| :--- | :--- | :--- | :--- | :--- |
| **`PacketParser`** (IPv4/UDP byte decoding) | Unit | JUnit 5 + raw byte arrays | Critical | A single off-by-one = security hole or crash |
| **`DnsDecoder`** (QNAME extraction) | Unit | JUnit 5 + crafted DNS payloads | Critical | Malformed DNS = bypass or crash |
| **`DomainTrie`** (insert, match, subdomain) | Unit | JUnit 5 | Critical | Wrong match = tracker leaks through |
| **`TrackerMatcher`** (category classification) | Unit | JUnit 5 | Critical | Wrong category = wrong block/allow decision |
| **`SocketAttributor`** (UID → app mapping) | Unit | JUnit 5 + MockK | High | Mocked `ConnectivityManager` — logic correctness |
| **`ConnectionLogDao`** (Room queries) | Integration | JUnit 5 + Room in-memory DB | High | Verifies reactive `Flow` emissions, batch inserts |
| **`TrackerRuleDao`** (rule loading) | Integration | JUnit 5 + Room in-memory DB | High | Ensures asset data loads correctly |
| **Use Cases** (business logic) | Unit | JUnit 5 + MockK + Turbine | High | Flow transformations, scoring algorithms |
| **ViewModels** (state management) | Unit | JUnit 5 + Turbine | High | MVI state emissions under various inputs |
| **`VpnStateHolder`** (`StateFlow` toggle) | Unit | JUnit 5 + Turbine | Medium | Simple state machine |
| **Compose UI** (screen rendering) | UI | Compose Testing + JUnit 4 | Medium | Semantic assertions on key screens |

---

## 3. Mandatory Security & Boundary Edge Cases

1. **Malformed packets:** Truncated, oversized, zero-length, and garbage byte payloads must fail safely (`null`) without crashing the TUN loop.
2. **DNS edge cases:** Compressed labels (pointer bytes `0xC0`), `QNAME > 253` chars, and empty `QNAME`.
3. **Trie boundary conditions:** Exact match vs. subdomain match, single-label domains, TLD-only inputs.
4. **Concurrency:** Simultaneous packet processing and batched DB writes under coroutine stress.
5. **UID edge cases:** `Process.INVALID_UID`, uninstalled apps, shared UIDs, and system processes (`android.system`).
6. **Category boundaries:** Domains in `ALLOW` categories must never be blocked; `BLOCK` categories must never leak.

---

## 4. Test Naming Convention

Use backtick-quoted behavior specifications structured as `Component - condition - expected result`:

```kotlin
@Test
fun `PacketParser - truncated IPv4 header with only 15 bytes - returns null safely`()

@Test
fun `DomainTrie - subdomain of blocked domain - returns parent category`()

@Test
fun `DnsDecoder - compressed label pointer at offset 0xC0 - resolves correctly`()
```
