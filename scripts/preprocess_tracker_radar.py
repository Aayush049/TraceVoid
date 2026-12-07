#!/usr/bin/env python3
"""
Preprocesses DuckDuckGo Tracker Radar domain JSON files (from either a checked-out
directory or a bare/no-checkout git clone) plus optional supplemental EasyList domains
into TraceVoid's flat `{domain: category}` asset file.

Usage:
  python scripts/preprocess_tracker_radar.py \
      --source /path/to/tracker-radar \
      --supplemental scripts/supplemental_easylist_domains.json \
      --output-dir app/src/main/assets/tracker_rules
"""

from __future__ import annotations

import argparse
import ipaddress
import json
import subprocess
from pathlib import Path
from typing import Iterable

ALLOW_CATEGORIES = {
    "CDN",
    "Online Payment",
    "Federated Login / SSO",
    "Federated Login",
    "SSO",
    "Consent Management Platform",
    "Non-Tracking",
    "Fraud Prevention",
}

BLOCK_PRIORITY = [
    "Malware",
    "Session Replay",
    "Ad Motivated Tracking",
    "Advertising",
    "Ad Fraud",
    "Analytics",
    "Third-Party Analytics Marketing",
    "Audience Measurement",
    "Action Pixels",
    "Tag Manager",
    "Obscure Ownership",
    "Unknown High Risk Behavior",
]

WARN_PRIORITY = [
    "Social - Share",
    "Support Chat Widget",
    "Embedded Content",
    "Social Network",
    "Social - Comment",
    "Badge",
]


def is_valid_hostname(domain: str) -> bool:
    clean = domain.strip().rstrip(".").lower()
    if not clean or "." not in clean:
        return False
    try:
        ipaddress.ip_address(clean)
        return False
    except ValueError:
        pass
    labels = clean.split(".")
    return all(bool(label) for label in labels)


def select_category(categories: list[str]) -> str | None:
    if not categories:
        return None
    cat_set = set(categories)
    if "Malware" in cat_set:
        return "Malware"
    # Preserve essential infrastructure domains unless explicitly malware.
    if cat_set & ALLOW_CATEGORIES:
        return None
    for candidate in BLOCK_PRIORITY:
        if candidate in cat_set:
            return candidate
    for candidate in WARN_PRIORITY:
        if candidate in cat_set:
            return candidate
    return None


def iter_tracker_radar_git(repo_path: Path) -> tuple[Iterable[dict], str]:
    commit = subprocess.check_output(
        ["git", "-C", str(repo_path), "rev-parse", "--short", "HEAD"],
        text=True,
    ).strip()
    tree_lines = subprocess.check_output(
        ["git", "-C", str(repo_path), "ls-tree", "-r", "--name-only", "HEAD:domains"],
        text=True,
        encoding="utf-8",
        errors="ignore",
    ).splitlines()

    # Use raw ls-tree to obtain blob object IDs and avoid Windows reserved filename checkout issues.
    raw_tree = subprocess.check_output(
        ["git", "-C", str(repo_path), "ls-tree", "-r", "HEAD:domains"],
        text=True,
        encoding="utf-8",
        errors="ignore",
    ).splitlines()
    oids = [line.split("\t", 1)[0].split()[2] for line in raw_tree if line.endswith(".json")]
    del tree_lines

    proc = subprocess.Popen(
        ["git", "-C", str(repo_path), "cat-file", "--batch"],
        stdin=subprocess.PIPE,
        stdout=subprocess.PIPE,
    )
    assert proc.stdin is not None and proc.stdout is not None
    payload = ("\n".join(oids) + "\n").encode("utf-8")
    raw_out, _ = proc.communicate(payload)

    records: list[dict] = []
    idx = 0
    total_len = len(raw_out)
    while idx < total_len:
        nl = raw_out.find(b"\n", idx)
        if nl == -1:
            break
        header = raw_out[idx:nl].decode("utf-8", errors="ignore")
        idx = nl + 1
        parts = header.split()
        if len(parts) < 3 or parts[1] != "blob":
            continue
        size = int(parts[2])
        body = raw_out[idx : idx + size]
        idx += size + 1
        try:
            records.append(json.loads(body))
        except json.JSONDecodeError:
            continue

    return records, f"duckduckgo-tracker-radar@{commit}"


def iter_tracker_radar_dir(domains_dir: Path) -> tuple[Iterable[dict], str]:
    records: list[dict] = []
    for json_file in domains_dir.rglob("*.json"):
        try:
            records.append(json.loads(json_file.read_text(encoding="utf-8")))
        except (OSError, json.JSONDecodeError):
            continue
    return records, "duckduckgo-tracker-radar@local"


def build_rules_map(
    records: Iterable[dict],
    supplemental_path: Path | None,
) -> dict[str, str]:
    rules: dict[str, str] = {}

    for entry in records:
        domain = str(entry.get("domain", "")).strip().rstrip(".").lower()
        if not is_valid_hostname(domain):
            continue
        category = select_category(entry.get("categories", []))
        if category is None:
            continue
        existing = rules.get(domain)
        if existing is None or (existing not in BLOCK_PRIORITY and category in BLOCK_PRIORITY):
            rules[domain] = category

    if supplemental_path and supplemental_path.exists():
        supplemental = json.loads(supplemental_path.read_text(encoding="utf-8"))
        for domain, category in supplemental.items():
            clean_domain = str(domain).strip().rstrip(".").lower()
            clean_category = str(category).strip()
            if is_valid_hostname(clean_domain) and clean_category and clean_domain not in rules:
                rules[clean_domain] = clean_category

    return dict(sorted(rules.items()))


def main() -> None:
    parser = argparse.ArgumentParser(description="Preprocess Tracker Radar rules for TraceVoid.")
    parser.add_argument("--source", type=Path, required=True, help="Path to tracker-radar repo or domains/ directory")
    parser.add_argument("--supplemental", type=Path, default=None, help="Optional supplemental JSON map")
    parser.add_argument("--output-dir", type=Path, required=True, help="Output assets/tracker_rules directory")
    args = parser.parse_args()

    source: Path = args.source
    if (source / ".git").exists():
        records, version = iter_tracker_radar_git(source)
    else:
        domains_dir = source / "domains" if (source / "domains").is_dir() else source
        records, version = iter_tracker_radar_dir(domains_dir)

    rules = build_rules_map(records, args.supplemental)

    args.output_dir.mkdir(parents=True, exist_ok=True)
    rules_file = args.output_dir / "trackerradar_domains.json"
    version_file = args.output_dir / "version.txt"

    rules_file.write_text(
        json.dumps(rules, separators=(",", ":"), ensure_ascii=True),
        encoding="utf-8",
    )
    version_file.write_text(f"{version}\nrules={len(rules)}\n", encoding="utf-8")
    print(f"Generated {rules_file} with {len(rules)} rules ({version}).")


if __name__ == "__main__":
    main()
