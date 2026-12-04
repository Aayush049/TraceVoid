# Phase 1: `VpnService` Foundation & Tunnel Loop

- **Status:** Completed (`2026-12-04`)
- **Target Spec:** [03_Network_and_Packet_Engine.md](../03_Network_and_Packet_Engine.md)

---

## 1. Planned Deliverables

- [x] Add Hilt, Coroutines, and base Clean Architecture packages (`core/`, `domain/`, `feature/`) *(completed in Phase 0 baseline)*
- [x] Create `TraceVoidApp` (`@HiltAndroidApp`) and register in `AndroidManifest.xml`
- [x] Subclass `android.net.VpnService` as `TraceVoidVpnService` and declare `BIND_VPN_SERVICE` + foreground service configuration
- [x] Configure `Builder.setSession()`, `addAddress("10.0.0.2", 32)`, and `addDnsServer("8.8.8.8")`
- [x] Implement TUN `FileInputStream` read loop with direct `ByteBuffer` pooling
- [x] Implement `VpnStateHolder` singleton (`StateFlow` for `ON` / `OFF` state)

---

## 2. Files Created / Modified

- **Created:**
  - `app/src/main/java/com/aayush/tracevoid/TraceVoidApp.kt`
  - `app/src/main/java/com/aayush/tracevoid/core/network/vpn/VpnStateHolder.kt`
  - `app/src/main/java/com/aayush/tracevoid/core/network/vpn/DirectByteBufferPool.kt`
  - `app/src/main/java/com/aayush/tracevoid/core/network/vpn/TunPacketReader.kt`
  - `app/src/main/java/com/aayush/tracevoid/core/network/vpn/TraceVoidVpnService.kt`
  - `app/src/main/res/drawable/ic_shield_notification.xml`
  - `app/src/test/java/com/aayush/tracevoid/core/network/vpn/VpnStateHolderTest.kt`
  - `app/src/test/java/com/aayush/tracevoid/core/network/vpn/DirectByteBufferPoolTest.kt`
  - `app/src/test/java/com/aayush/tracevoid/core/network/vpn/TunPacketReaderTest.kt`
- **Modified:**
  - `app/src/main/AndroidManifest.xml`
  - `app/src/main/res/values/strings.xml`
  - `Project_Information/07_Implementation_Roadmap.md`
  - `Project_Information/progress/README.md`
  - `Project_Information/progress/Phase_1_Vpn_Foundation.md`

---

## 3. Implementation Notes & Deviations

- **Zero-Internet Guarantee Preserved:** `AndroidManifest.xml` declares `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, and `POST_NOTIFICATIONS` alongside `TraceVoidVpnService` (`BIND_VPN_SERVICE`, `foregroundServiceType="specialUse"`), while intentionally declaring **no** `INTERNET` permission per [ADR-007](../decisions/ADR-007_Local_Only_No_Firebase.md).
- **Direct Buffer Pool & TUN Read Separation:** Extracted `DirectByteBufferPool` (`32,767`-byte off-heap buffers, max pool size `16`) and `TunPacketReader` (`ReadableByteChannel` read loop on `FileInputStream.channel`) so buffer reuse, `flip()`, and `finally` release guarantees are unit-testable on the JVM without Android framework mocks.
- **TUN Routing Scope in Phase 1:** `TraceVoidVpnService` configures `addAddress("10.0.0.2", 32)`, `addDnsServer("8.8.8.8")`, `addRoute("0.0.0.0", 0)`, `setMtu(1500)`, and `addDisallowedApplication(packageName)`. Phase 1 reads raw packets into pooled direct buffers via `onPacketCaptured`; binary IPv4/UDP/DNS parsing and forwarding/sinkholing will be wired in Phases 2–3.

---

## 4. Verification & Test Results

- **Unit Tests (`.\gradlew.bat testDebugUnitTest`):** Passed (`14` tests total, `0` failures, `0` errors, `0` skipped):
  - `VpnStateHolderTest` (`4` tests, JUnit 5 + Turbine)
  - `DirectByteBufferPoolTest` (`6` tests, JUnit 5)
  - `TunPacketReaderTest` (`3` tests, JUnit 5 + MockK + Coroutines Test)
  - `ExampleUnitTest` (`1` test, JUnit 5)
- **Static Analysis (`.\gradlew.bat lintDebug`):** Passed (`BUILD SUCCESSFUL`, `0` new lint warnings/errors in Phase 1 files).
- **Debug Build (`.\gradlew.bat assembleDebug`):** Passed (`BUILD SUCCESSFUL`).
- **Device/Emulator VPN QA:** Not yet run (UI VPN toggle / permission prompt is scheduled for Phase 4).
