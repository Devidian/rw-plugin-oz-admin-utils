# AGENTS.md

## Repository Purpose
This repository owns server administration support, moderation safety, anti-griefing, sleep flow, and operational utility behavior for Rising World Unity.

It must remain usable standalone. Workspace-root orchestration is optional and must never be required for build, release, or local agent operation.

## Ownership
Owns:
- mount ownership protection and theft-related workflows
- sleep announcements, AFK handling, and optional sleep-time acceleration
- admin-focused operational utility behavior, settings, events, and persistence
- scheduled and manual server restart coordination and execution

Does not own:
- generic shared helpers that belong in `rw-plugin-oz-tools`
- Discord bridge delivery logic
- land claim, GPS, or intercom domain logic

## Mandatory Workflow Rules
- Preserve the Java 25 baseline.
- Preserve Maven build and GitHub tag-release behavior.
- Keep dependencies minimal and runtime-safe.
- Use `rw-plugin-oz-tools` for reusable infrastructure.
- Follow `.codex/agents/*.toml` for local agent roles, task classes, context loading, and escalation.
- Follow `docs/policies/repository-policy.md` for reusable governance rules.
- Keep `README.md`, `HISTORY.md`, and `PLANS.md` aligned with behavior or structure changes.
- Keep the `plugin.yml` entry class as the sole Rising World `Listener` and sole
  `registerEventListener(...)` target. It may only wire lifecycle, delegate
  events/settings, and expose thin compatibility facades; feature workflows,
  persistence, UI, integrations, and timers belong in thematic classes.

## Validation
- Run `mvn -B -DskipTests package` for build-impacting changes.
- Run `mvn -B test` when tests exist.
- Verify new Rising World API usage before relying on it.
- Review moderation, sleep flow, event logging, and persistence impact for user-visible changes.

## CodeMap

For unfamiliar modules and cross-repository impact, start at [the local CodeMap](.codemap/README.md) and use the [CodeMap skill](.agents/skills/codemap/SKILL.md). Verify relevant source and update and validate affected entries when indexed information changes.

## Temporary resources — definition of done

- Every agent owns its scratch files, processes and delegated work. Pass these
  rules to every delegate. Use a private `mktemp -d` run under an absolute
  `RW_TEMP_ROOT` (default `${XDG_CACHE_HOME:-$HOME/.cache}/risingworld/runs`)
  outside Git or explicitly ignored. Record task, owner and state in RUN,
  assign unique subdirectories and track shared users until the last exits.
- Reuse safe persistent Maven, Yarn and npm caches. Serialize conflicting
  installs or isolate divergent artifacts, SNAPSHOTs and clean verification.
  Never routinely copy whole caches. Remove temporary stores after use.
- At last use, including failure or cancellation, stop owned services and
  remove disposable outputs. Use teardown where safe. Automate deletion only
  inside verified owned scratch areas. Never sweep TMPDIR, shared caches,
  active or foreign runs, or delete by age. Before removing clones or worktrees
  verify delivery, dirty files, local-only history and other users. Preserve
  needed work and branches. Use `git worktree remove`, never recursive deletion
  of registered trees. Review stale registrations before pruning.
- Verify delegates finished, cleanup and Git registrations before closing.
  Report cleanup even if empty. List each required recovery item or blocker
  with absolute path, task, owner, reason, approximate size and cleanup date
  or trigger. Recheck at that point. Unresolved cleanup stays open.
