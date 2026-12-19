# Remote source and cloud build status

## Source import (alpha.6)
Commit 138492f3466491646015afc1b3c154a1c12caecd imports all 27 files from the local alpha.6 snapshot, verified against exact Git blob hashes. All 14 remote-only files at the prior main commit were preserved. The current complete KubeJS source, all six regression scripts, changelogs and release gate are now available on main. Prior status documents and README sections that describe missing source imports are historical.

The original alpha.1–alpha.6 commit history and tags remain in the Git bundle; the snapshot import does not reconstruct those historical commits or tags. No force push is required.

## Module merge (alpha.17)
The two modules are now one mod. The standalone `guardian_combat_ai` mod no longer declares its own `@Mod` or container: its sources (`dev/tln/guardian/**`), its data tags (`data/guardian_combat_ai/**`), its access transformers and its balance self-tests moved into the `neoforge/` project (`neoforge/guardian-tests/`), and `CombatBootstrap` calls `GuardianCombatAI.install(container)` to register the golem listeners and `Settings.SPEC` on the one `tln_combat_ci` container. There is now a single `neoforge.mods.toml`, a single `accesstransformer.cfg` and a single release JAR `tln-combat-ci-0.1.0-native-alpha.17.jar`. The persistent-data keys and the data-pack tag namespace deliberately stay `guardian_combat_ai` so existing worlds keep their golem state. Local `clean build`, 60/60 headless GameTests and 457 golem pure-function assertions pass.

## Siege, evasion and faction targeting (alpha.18)
Five native tracks land together as `0.1.0-native-alpha.18`: `NativeSiege` leaps a 1–2 block gap and stacks a same-faction shoulder to climb a wall, `NativeEvasion` strafes on any *non-melee* blow (keyed off the vanilla `DamageTypeTags.IS_PROJECTILE`/`IS_EXPLOSION` so firearms and blasts count) and breaks for cover on a rapid streak — at a goal priority below the profession manoeuvre, `NativeSkills.allied` plus the new `LivingChangeTargetEvent` listener stop a role from acquiring a same-faction target (a skeleton clipping a zombie no longer draws aggro), the shield role holds its guard up toward its target every tick, and `NativeFireControl` holds an arced shot when a same-faction ally stands in the corridor. Commits `5d1c44c` (features) and `25a9fdf` (GameTest fixes). Four new GameTests, headless suite 64/64.

## Repository merge (alpha.16)
The standalone `guardian-combat-ai` repository was folded into this repository with `git subtree add --prefix=guardian`, preserving its full commit history as the second parent of merge commit `1b92f79` (guardian tip `260cc39`). Everything from that project now lives under `guardian/**` (LICENSE, README, `build.gradle`, `src/`, `tests/`, `tools/`, `dist/`, its own `.github/`), so the two projects are one repository while the NeoForge path filters (`neoforge/**`, `kubejs/**`, `tests/**`) are unaffected. Pushed to main as `d44ad78..476d82e`.

## Verified CI
- Minecraft 1.21.1, NeoForge 21.1.265, Java 21, Gradle 9.2.1, ModDevGradle 2.0.149.
- Native alpha.18 (commit `25a9fdf`): NeoForge 1.21.1 CI run [50434060186](https://github.com/chen209838-prog/thl2026/actions/runs/50434060186) and Static/mocked AI checks run [50434060107](https://github.com/chen209838-prog/thl2026/actions/runs/50434060107) — both success (build, single release JAR, 64/64 headless GameTests).
- Native alpha.16 (commit `d44ad78`): NeoForge 1.21.1 CI run [50423591488](https://github.com/chen209838-prog/thl2026/actions/runs/50423591488) and Static/mocked AI checks run [50423591612](https://github.com/chen209838-prog/thl2026/actions/runs/50423591612) — both success (build, single release JAR, 60/60 headless GameTests).
- Native alpha.15 (commit `a64f8e2`): NeoForge 1.21.1 CI run [50419666348](https://github.com/chen209838-prog/thl2026/actions/runs/50419666348) and Static/mocked AI checks run [50419666320](https://github.com/chen209838-prog/thl2026/actions/runs/50419666320) — both success.
- Merge/readme/dist commit `476d82e`: Static/mocked AI checks run [50423903235](https://github.com/chen209838-prog/thl2026/actions/runs/50423903235) — success.
- Build probe #1: https://github.com/chen209838-prog/thl2026/actions/runs/47439414297 — success.
- Headless GameTest #4: https://github.com/chen209838-prog/thl2026/actions/runs/47445302397 — success, including dependency resolution, compilation, two required GameTests and log artifacts.
- Complete source snapshot static/mock suite: https://github.com/chen209838-prog/thl2026/actions/runs/47445719866 — success.
- Complete source snapshot NeoForge build/test: https://github.com/chen209838-prog/thl2026/actions/runs/47445719879 — check live status on Actions.

The Java JAR is a build/API probe, not the complete combat mod. GameTests verify entity NBT/equipment restoration and target assignment/clear, not the full KubeJS or modpack AI. Full pack dependencies, compatibility, real role behavior, Boss gameplay, client rendering, multiplayer and performance remain release gates. Follow RELEASE_GATE.md; keep firearm sound/reload mechanics excluded. No change to existing base attributes or damage multipliers.

Use `gradle -p neoforge clean build` and `gradle -p neoforge runGameTestServer` with JDK 21 and Gradle 9.2.1 locally, or Actions in GitHub. Full source can now be checked out from main.
