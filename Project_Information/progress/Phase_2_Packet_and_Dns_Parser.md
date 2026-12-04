# Phase 2: Binary Packet Parsing & DNS Decoder

- **Status:** Not Started
- **Target Specs:** [03_Network_and_Packet_Engine.md](../03_Network_and_Packet_Engine.md), [06_Testing_Strategy.md](../06_Testing_Strategy.md)

---

## 1. Planned Deliverables

- [ ] Implement `IpPacket` model & IPv4 header decoding in `PacketParser` (header length, protocol byte `17 = UDP` / `6 = TCP`, source/dest IPs)
- [ ] Implement `UdpPacket` model & UDP header decoding (source/destination ports, length)
- [ ] Implement `DnsPacket` model & Port 53 `DnsDecoder` (`QNAME`, `QTYPE`, compressed pointer `0xC0` handling)
- [ ] Add JUnit 5 unit tests covering malformed/truncated packets and DNS edge cases

---

## 2. Files Created / Modified

*(To be recorded as Phase 2 is implemented)*

---

## 3. Implementation Notes & Deviations

*(Record byte-offset, zero-allocation, and malformed-input safety notes here)*

---

## 4. Verification & Test Results

*(Record JUnit 5 test runs and edge-case coverage here)*
