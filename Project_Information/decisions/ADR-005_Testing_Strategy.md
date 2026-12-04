# ADR-005: Defense-in-Depth Testing Strategy

- **Status:** Decided (`2026-11-25`)
- **Canonical Spec:** [06_Testing_Strategy.md](../06_Testing_Strategy.md)

## Decision
Adopt a multi-layer testing pyramid heavily weighted toward fast JUnit 5 + MockK + Turbine unit tests for the packet engine (`PacketParser`, `DnsDecoder`, `DomainTrie`, `TrackerMatcher`) and business logic, backed by Room in-memory integration tests and selective Compose UI/manual VPN verification.

## Rationale
In a network security/privacy sentry, a single off-by-one byte offset or DNS label pointer bug can crash the VPN loop or silently leak tracker traffic. Unit-testing crafted binary payloads and boundary cases gives fast, deterministic safety coverage.
