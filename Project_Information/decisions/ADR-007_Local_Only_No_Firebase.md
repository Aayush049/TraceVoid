# ADR-007: Local-Only Persistence — No Firebase or Cloud Backend

- **Status:** Decided (`2026-12-04`)
- **Canonical Spec:** [04_Data_Layer_and_Tracker_Rules.md](../04_Data_Layer_and_Tracker_Rules.md#1-local-only-persistence-policy)

## Decision
Do **not** integrate Firebase Authentication, Cloud Firestore, Firebase Analytics, Crashlytics, or any remote backend into TraceVoid. Keep all connection logs, tracker rules, and user preferences strictly on-device via Room 3, Jetpack DataStore, and bundled assets.

## Context & Alternatives Considered
- **Firebase Auth + Cloud Firestore:** Rejected because both require network access and store user/device data on external servers, directly violating TraceVoid's zero-exfiltration, zero-internet-permission privacy guarantee. TraceVoid audits per-device app UIDs via `ConnectivityManager.getConnectionOwnerUid()`, so there is no multi-user cloud data model.
- **Firebase Analytics / Crashlytics:** Rejected because embedding third-party telemetry SDKs inside an app built to block third-party trackers undermines user trust and adds unwanted network dependencies.

## Consequences
- Zero external server costs, zero login friction for users/reviewers, and full preservation of the local-loopback privacy guarantee.
- If over-the-air rule updates are added in a future version, prefer a simple read-only static JSON fetch (with explicit user opt-in) or offline file import rather than a full backend/auth stack.
