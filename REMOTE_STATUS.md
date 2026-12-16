# Remote source and cloud build status

## 2026-12-05 原生战地征召

原生实验模式已接入按缺口补员、双重装近卫席位、持久化征召记录和退役回退。迁移与验证见 [本轮开发与测试记录](neoforge/NATIVE_FIELD_RECRUITMENT.md)。

## Source import (alpha.6)
Commit 138492f3466491646015afc1b3c154a1c12caecd imports all 27 files from the local alpha.6 snapshot, verified against exact Git blob hashes. All 14 remote-only files at the prior main commit were preserved. The current complete KubeJS source, all six regression scripts, changelogs and release gate are now available on main. Prior status documents and README sections that describe missing source imports are historical.

The original alpha.1–alpha.6 commit history and tags remain in the Git bundle; the snapshot import does not reconstruct those historical commits or tags. No force push is required.

## Verified CI
- Minecraft 1.21.1, NeoForge 21.1.265, Java 21, Gradle 9.2.1, ModDevGradle 2.0.149.
- Build probe #1: https://github.com/chen209838-prog/thl2026/actions/runs/47439414297 — success.
- Headless GameTest #4: https://github.com/chen209838-prog/thl2026/actions/runs/47445302397 — success, including dependency resolution, compilation, two required GameTests and log artifacts.
- Complete source snapshot static/mock suite: https://github.com/chen209838-prog/thl2026/actions/runs/47445719866 — success.
- Complete source snapshot NeoForge build/test: https://github.com/chen209838-prog/thl2026/actions/runs/47445719879 — check live status on Actions.

The Java JAR is a build/API probe, not the complete combat mod. GameTests verify entity NBT/equipment restoration and target assignment/clear, not the full KubeJS or modpack AI. Full pack dependencies, compatibility, real role behavior, Boss gameplay, client rendering, multiplayer and performance remain release gates. Follow RELEASE_GATE.md; keep firearm sound/reload mechanics excluded. No change to existing base attributes or damage multipliers.

Use `gradle -p neoforge clean build` and `gradle -p neoforge runGameTestServer` with JDK 21 and Gradle 9.2.1 locally, or Actions in GitHub. Full source can now be checked out from main.
