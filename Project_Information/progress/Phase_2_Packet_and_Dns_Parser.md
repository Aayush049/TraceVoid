# Phase 2: Binary Packet Parsing & DNS Decoder

- **Status:** Completed (`2026-12-07`)
- **Target Specs:** [03_Network_and_Packet_Engine.md](../03_Network_and_Packet_Engine.md), [06_Testing_Strategy.md](../06_Testing_Strategy.md)

---

## 1. Planned Deliverables

- [x] Implement `IpPacket` model & IPv4 header decoding in `PacketParser` (header length, protocol byte `17 = UDP` / `6 = TCP`, source/dest IPs)
- [x] Implement `UdpPacket` model & UDP header decoding (source/destination ports, length)
- [x] Implement `DnsPacket` model & Port 53 `DnsDecoder` (`QNAME`, `QTYPE`, compressed pointer `0xC0` handling)
- [x] Add JUnit 5 unit tests covering malformed/truncated packets and DNS edge cases

---

## 2. Files Created / Modified

- **Created:**
  - `app/src/main/java/com/aayush/tracevoid/core/network/parser/ByteBufferExt.kt`
  - `app/src/main/java/com/aayush/tracevoid/core/network/parser/IpPacket.kt`
  - `app/src/main/java/com/aayush/tracevoid/core/network/parser/UdpPacket.kt`
  - `app/src/main/java/com/aayush/tracevoid/core/network/parser/DnsPacket.kt`
  - `app/src/main/java/com/aayush/tracevoid/core/network/parser/ParsedPacket.kt`
  - `app/src/main/java/com/aayush/tracevoid/core/network/parser/PacketParser.kt`
  - `app/src/main/java/com/aayush/tracevoid/core/network/parser/DnsDecoder.kt`
  - `app/src/test/java/com/aayush/tracevoid/core/network/parser/PacketParserTest.kt`
  - `app/src/test/java/com/aayush/tracevoid/core/network/parser/DnsDecoderTest.kt`
- **Modified:**
  - `app/src/main/java/com/aayush/tracevoid/core/network/vpn/TraceVoidVpnService.kt`
  - `Project_Information/07_Implementation_Roadmap.md`
  - `Project_Information/progress/README.md`
  - `Project_Information/progress/Phase_2_Packet_and_Dns_Parser.md`

---

## 3. Implementation Notes & Deviations

- **Zero-Copy Direct `ByteBuffer` Access:** `ByteBufferExt.kt` reads network-order fields using absolute `ByteBuffer.get(index)` calls, preserving `position()`/`limit()` and avoiding `ByteArray` copies or `ByteBuffer.order()` sensitivity on direct buffers.
- **IPv4 Scope & Header Validation:** `PacketParser` validates version (`4`), IHL (`>= 5`, `headerLength >= 20`, `headerLength <= available`), and `totalLength` (`headerLength <= totalLength <= available`), rejecting truncated, oversized, and non-IPv4 packets with `null`. IPv6 support remains outside Phase 2's IPv4 scope.
- **UDP & DNS Boundary Safety:** `PacketParser.parseUdpHeader` validates `length >= 8` and `length <= ipPacket.payloadLength`. `DnsDecoder` uses a `ThreadLocal<StringBuilder>` to reconstruct `QNAME` without per-packet builder allocations, enforces `QNAME <= 253` characters, rejects empty `QNAME` and non-printable bytes, and guards `0xC0` compression pointers against header offsets (`< 12`), out-of-bounds offsets, self-loops, and cycles (`> 16` jumps).
- **TUN Hook Integration:** `TraceVoidVpnService.onPacketCaptured` now decodes incoming `tun0` buffers via `PacketParser`, ready for Phase 3 attribution, `DomainTrie` matching, and batched Room logging.

---

## 4. Verification & Test Results

- **Unit Tests (`.\gradlew.bat testDebugUnitTest --console=plain`):** Passed (`41` tests total, `0` failures, `0` errors, `0` skipped):
  - `PacketParserTest` (`15` tests, JUnit 5 — direct `ByteBuffer`, IPv4 options `IHL > 5`, TCP/UDP, truncated/oversized/malformed headers, little-endian buffer order, Port 53 vs non-53 UDP)
  - `DnsDecoderTest` (`12` tests, JUnit 5 — `A`/`AAAA`/`HTTPS`, `isQuery` filtering, single & chained `0xC0` compression pointers, cyclic/header/OOB pointers, empty `QNAME`, `253`-char boundary & `254`-char rejection, truncated/reserved/garbage inputs)
  - Existing Phase 1 / baseline tests (`14` tests: `VpnStateHolderTest`, `DirectByteBufferPoolTest`, `TunPacketReaderTest`, `ExampleUnitTest`)
- **Static Analysis (`.\gradlew.bat lintDebug --console=plain`):** Passed (`BUILD SUCCESSFUL`, `0` errors, `0` new warnings in Phase 2 files).
- **Debug Build (`.\gradlew.bat assembleDebug --console=plain`):** Passed (`BUILD SUCCESSFUL`).
