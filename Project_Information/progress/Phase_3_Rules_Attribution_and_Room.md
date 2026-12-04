# Phase 3: Rule Matching, App Attribution & Room 3

- **Status:** Not Started
- **Target Specs:** [03_Network_and_Packet_Engine.md](../03_Network_and_Packet_Engine.md), [04_Data_Layer_and_Tracker_Rules.md](../04_Data_Layer_and_Tracker_Rules.md)

---

## 1. Planned Deliverables

- [ ] Implement `SocketAttributor` (`API 29+` `ConnectivityManager.getConnectionOwnerUid()` + `PackageManager` UID cache)
- [ ] Preprocess & bundle DuckDuckGo Tracker Radar JSON into `assets/tracker_rules/`
- [ ] Implement `DomainTrie` ($O(k)$ reverse-prefix matcher) and `TrackerMatcher` (BLOCK / ALLOW / WARN classification)
- [ ] Configure `TraceVoidDatabase` (`Room 3`), `ConnectionLogEntity`, `TrackerRuleEntity`, and DAOs
- [ ] Wire coroutine channel batching for `ConnectionLogEntity` inserts and `RoomDatabase.Callback.onCreate()` seeding
- [ ] Configure Jetpack DataStore for local preferences

---

## 2. Files Created / Modified

*(To be recorded as Phase 3 is implemented)*

---

## 3. Implementation Notes & Deviations

*(Record Trie load latency, DB batch sizes, and DuckDuckGo rule counts here)*

---

## 4. Verification & Test Results

*(Record `DomainTrie`, `TrackerMatcher`, `SocketAttributor`, and Room in-memory DAO test results here)*
