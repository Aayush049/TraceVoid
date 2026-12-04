# Git Workflow & Commit Rules

> **Module Responsibility:** Industry-standard Git branching, commit formatting, commit authorship purity, pre-merge quality gates, and repository hygiene rules for TraceVoid.

---

## 1. Branching Strategy (Trunk-Based / Short-Lived Branches)

- **Protect `main`:** `main` must always remain buildable and pass all tests. Never develop directly on `main`; use short-lived branches and merge back once verified.
- **Standard Branch Naming:**
  - `feat/<scope>` — new functionality (e.g., `feat/vpn-tunnel-loop`, `feat/dns-decoder`)
  - `fix/<scope>` — bug fixes (e.g., `fix/dns-pointer-bounds`)
  - `test/<scope>` — test additions (e.g., `test/packet-parser-edge-cases`)
  - `refactor/<scope>` — code restructuring with no behavior change
  - `docs/<scope>` — documentation updates (e.g., `docs/modular-specs`)
  - `chore/<scope>` — Gradle, dependency, or tooling maintenance
- **Branch Cleanup:** Delete merged branches immediately after merging into `main`.

---

## 2. Commit Message Standard (**Conventional Commits**)

Use `<type>(<scope>): <imperative summary>` (≤ 72 characters, lowercase, no trailing period):

- **Allowed Types:** `feat`, `fix`, `refactor`, `test`, `docs`, `perf`, `chore`, `build`
- **Scopes (aligned with packages):** `vpn`, `parser`, `dns`, `trie`, `attribution`, `db`, `domain`, `ui`, `splash`, `deps`, `docs`
- **Examples:**
  - `feat(vpn): implement TUN read loop with ByteBuffer pool`
  - `fix(dns): guard against cyclic 0xC0 compression pointers`
  - `test(trie): add subdomain and TLD boundary cases`
  - `perf(db): batch ConnectionLogEntity inserts via channel`

---

## 3. Authorship & No-AI-Marker Policy (Strict)

- **Zero AI Markers in Commits:** Never include AI watermarks, generated-by footers, tool signatures, or `Co-authored-by:` trailers referencing any AI model, agent, or assistant in commit messages, commit bodies, or PR descriptions.
- **Clean Contributor History:** Only the human repository author/maintainer should appear in Git commit authorship (`Author` / `Committer`) and GitHub contributor graphs.

---

## 4. Atomic Commits & History Hygiene

- **One Logical Change per Commit:** Do not bundle unrelated features, formatting sweeps, and documentation changes into a single commit.
- **Linear, Readable `main`:** Squash-merge (or rebase) noisy WIP commits before merging into `main`.
- **No Force-Push on `main`:** Never run `git push --force` on `main`. Use `--force-with-lease` only on your own unmerged feature branch if rebasing.
- **Inspect Before Staging:** Avoid blind `git add .`; always review `git status` and `git diff` before staging.

---

## 5. Pre-Merge Quality Gate

Before merging any branch into `main`:
1. Debug build succeeds (`./gradlew assembleDebug`).
2. Unit tests pass (`./gradlew testDebugUnitTest`).
3. Static checks / Android Lint pass with no new errors.
4. Phase progress log is updated in [progress/README.md](./progress/README.md) when completing phase deliverables.

---

## 6. Android Repository Hygiene & Security

- **Never Commit Secrets or Signing Keys:** Exclude `*.jks`, `*.keystore`, `keystore.properties`, `local.properties`, `.env`, and any credentials.
- **Ignore Local IDE Churn:** Machine-specific Android Studio files (such as `.idea/deploymentTargetSelector.xml` and `workspace.xml`) must remain ignored/untracked rather than polluting commits.
- **Exclude Build Outputs:** Keep `/build`, `.gradle/`, and generated APKs out of Git.
