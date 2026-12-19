# Native alpha.17 — Guardian Combat AI merged into the mod

This release folds the standalone **Guardian Combat AI** project into the native mod. There is now
one repository and **one mod** (`tln_combat_ci`): the hostile-mob intelligence and the iron/snow
golem intelligence ship together in a single JAR.

- **Repository** — the original `guardian-combat-ai` repository was imported with
  `git subtree add --prefix=guardian`, keeping its full history as the second parent of merge commit
  `1b92f79`. After this release the golem gameplay sources live in
  `neoforge/src/main/java/dev/tln/guardian/`, the data-pack tags in
  `neoforge/src/main/resources/data/guardian_combat_ai/`, and the pure-function balance checks in
  `neoforge/guardian-tests/`. The `guardian/` folder keeps the original README/LICENSE/tools as
  reference; its build scripts, `.github` and `dist` were removed because the project no longer
  builds on its own.
- **Single mod** — `GuardianCombatAI` no longer carries its own `@Mod`. `CombatBootstrap` calls
  `GuardianCombatAI.install(container)`, so the golem listeners and the SERVER config register on the
  same `tln_combat_ci` container. The access transformer, `neoforge.mods.toml` and the version string
  are merged into the one mod (`0.1.0-native-alpha.17`).
- **Saved-data compatibility** — the `guardian_combat_ai` resource namespace is deliberately kept
  for persistent-data keys (`guardian_combat_ai.home4.*`, `…mark.*`) and the data-pack tag folder, so
  existing worlds keep their golem state. The config file simply moves to
  `serverconfig/tln_combat_ci-server.toml`.
- **Activation** — the golem half is active as soon as the mod loads (it still honours its own
  `general.enabled` / `iron.enabled` / `snow.enabled` config). The hostile-mob half stays lazy behind
  `-Dtln.ci.nativeLab=true` as before.
- **CI** — `neoforge-ci.yml` now runs the guardian balance self-tests (457 assertions across
  iron/snow balance, range rules, visual and display budgets) before the Gradle build, and the
  release-JAR check additionally asserts `dev/tln/guardian/GuardianCombatAI.class` and
  `data/guardian_combat_ai/tags/entity_type/friendly.json` are packaged.

Verified locally: `clean build` succeeds, the headless server reports
`All 60 GameTests reported TLN_GAMETEST_PASS`, and the ported balance self-tests pass
(38 / 36 / 39 / 344 / 133 assertions).
