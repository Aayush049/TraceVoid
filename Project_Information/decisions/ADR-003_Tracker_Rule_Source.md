# ADR-003: Tracker Rule Source — DuckDuckGo Tracker Radar

- **Status:** Decided (`2026-11-25`)
- **Canonical Spec:** [04_Data_Layer_and_Tracker_Rules.md](../04_Data_Layer_and_Tracker_Rules.md#3-tracker-rule-ingestion-pipeline)

## Decision
Use **DuckDuckGo Tracker Radar** as the primary tracker domain source, supplemented with curated EasyList domains, pre-processed at build time into `assets/tracker_rules/trackerradar_domains.json`.

## Comparison & Rationale

| Criteria | DuckDuckGo Tracker Radar (Chosen) | EasyList | AdGuard |
| :--- | :--- | :--- | :--- |
| **Format** | JSON (per-domain files, easy to parse) | Text filter syntax (complex regex) | Mixed filter + JSON |
| **Categorization** | Rich (24 categories: Analytics, Advertising, Session Replay, etc.) | No categories | Partial |
| **Maintenance** | Actively maintained via automated crawls | Community maintained | Company maintained |
| **License** | CC BY-NC-SA 4.0 (suitable for non-commercial) | GPL | GPL |
| **Domain count** | ~5,000 entities (~50,000+ domains/subdomains) | ~70,000 filters (many URL patterns) | ~40,000 |
| **False positive rate** | Low (CDN, Payment, SSO marked non-tracking) | Higher (broad pattern matching) | Medium |

## Consequences
Rich category metadata allows TraceVoid to distinguish high-risk trackers (`BLOCK`) from essential infrastructure (`ALLOW` — CDN, Online Payment, SSO) and user-choice widgets (`WARN`).
