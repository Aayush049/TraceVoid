# Phase 1: `VpnService` Foundation & Tunnel Loop

- **Status:** Not Started
- **Target Spec:** [03_Network_and_Packet_Engine.md](../03_Network_and_Packet_Engine.md)

---

## 1. Planned Deliverables

- [x] Add Hilt, Coroutines, and base Clean Architecture packages (`core/`, `domain/`, `feature/`) *(completed in Phase 0 baseline)*
- [ ] Create `TraceVoidApp` (`@HiltAndroidApp`) and register in `AndroidManifest.xml`
- [ ] Subclass `android.net.VpnService` as `TraceVoidVpnService` and declare `BIND_VPN_SERVICE` + foreground service configuration
- [ ] Configure `Builder.setSession()`, `addAddress("10.0.0.2", 32)`, and `addDnsServer("8.8.8.8")`
- [ ] Implement TUN `FileInputStream` read loop with direct `ByteBuffer` pooling
- [ ] Implement `VpnStateHolder` singleton (`StateFlow` for `ON` / `OFF` state)

---

## 2. Files Created / Modified

*(To be recorded as Phase 1 is implemented)*

---

## 3. Implementation Notes & Deviations

*(Record any manifest permission findings, e.g., socket forwarding requirements, foreground service types, or buffer sizing notes)*

---

## 4. Verification & Test Results

*(Record unit tests, emulator/device VPN verification, and command outputs here)*
