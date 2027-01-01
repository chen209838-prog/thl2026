# Next task

Implementation history lives in [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md) (per-slice, English)
and [CHANGELOG.md](CHANGELOG.md) (per-slice, Chinese); the authoritative acceptance checklist is
[RELEASE_GATE.md](RELEASE_GATE.md). This file records only the next step.

Engineering quality (direction C) is done: GameTest structure shaping is shared through
`NativeTestSupport`, the CI GameTest check is derived from the sources, and the status docs no
longer restate each other's narratives.

Performance (direction D) is done for the code side: the every-mob tick hook no longer allocates,
and `nativeHostileLoad` records a repeatable 120-entity baseline. A real MSPT/TPS number still
needs a live dedicated-server run.

Cross-cutting behaviour (alpha.18) is done: humanoid siege (leap a 1–2 block gap and stack a
same-faction shoulder to climb a wall), non-melee evasion (strafe and cover, keyed off the vanilla
projectile/explosion damage tags so firearms and blasts count, below the profession goal), same-
faction retarget refusal, continuous shield guard, and fire control over an ally-occupied corridor.
This is not part of the 146-role-by-role count below.

Visual/audio layer (alpha.19–alpha.21) runs in parallel: alpha.19 added the pure-mapping
cast/release/impact audio and landing-feedback layer (`NativeCombatFx`); alpha.20 takes over the
vanilla zombie and skeleton renderers with a client-only GeckoLib `GeoReplacedEntity` rig (idle /
walk / attack) — the undead sample pair — reusing the byte-for-byte vanilla skins; alpha.21 turns
GeckoLib into a **soft/optional** dependency with a guarded, opt-out registration
(`-Dtln.ci.undeadRig=false`), so a client without GeckoLib still loads and keeps vanilla models.
All three slices are client-only and leave the 146-role count untouched. Next on this track: accept
the rig on a real client and extend it past the undead pair.

Release readiness (alpha.22, direction E) is done for the switches: every native gate now defaults
on (`tln.ci.nativeLab` and `tln.ci.elderUtility` read `parseBoolean(System.getProperty(...,"true"))`),
so the mod is fully active on install and a pack opts out with `=false`; `tln.ci.importLegacy`
stays `false` on purpose (it suppresses squad assembly while on, so it cannot coexist with "all
effects on"); the headless GameTest run pins `tln.ci.nativeLab=false` for determinism. Accepting the
JAR on a real client/server is still the gate that matters.

Boss skill-action audit (alpha.23) is done: the four bosses' offer gate, eligibility gate and
executors were reconciled, and the two skills that live outside the `NativeBossActions` table
(`repel`, `boss_illusion`) now read the same authored reach at both gates through the pure
`NativeBosses.reach`, so the warden shoves within 100 and the elder floods within 196 instead of
listing a band they could never fire in. The `boss_illusion` boss path also gained the pure-mapping
assertions it was missing (previously only the evoker path was covered). No role or `roles.json`
change; the headless count stays 68.

Config surface (alpha.24, direction E) is done: the hostile half's eleven hot-path switches
(`bossSkills`, `elderUtility`, `evasion`, `hordes`, `ghastVolley`, `roleNames`, `fireControl`,
`difficulty`, `demolition`, `mobility`, `importLegacy`) now live in a real NeoForge SERVER config
(`serverconfig/tln_combat_ci-native-server.toml`, via the new `NativeConfig`), so a pack can see and
edit them instead of only passing `-Dtln.ci.disableXxx`. A JVM property still wins as a
highest-precedence override, so existing launch scripts keep working byte-for-byte, and the two
launch gates that must run before config load (`tln.ci.nativeLab`) or are client-side
(`tln.ci.undeadRig`) deliberately stay JVM-only. The `nativeRegistry` test gained eight regressions;
the headless count stays 68. Next on this track: drive real-client/server acceptance so the config
file is exercised in situ.

Soft-dependency guard is covered and shipped as alpha.25: `tests/check_optional_deps.sh`
pins the "optional dependency + guard + opt-out switch" pattern (GeckoLib declared optional, the
client entry free of any GeckoLib import and guarded by the switch and the `ModList` check, the types
isolated in the delegated `UndeadRenderers`), wired into the CI `policy-regressions` job. The slice
also bumps the version to `0.1.0-native-alpha.25` (the only source delta over alpha.24 is the version
string), so CI rebuilds the release JAR. The remaining E work — real client/server acceptance, a
modpack compatibility matrix and legacy-save rollback — still needs a live instance.

Boss phase skill groups (alpha.26) are done: the skills each boss phase unlocks used to exist only
as inline `phase>=N` control flow inside `NativeBosses.options`, so the ladder was unreadable and
untestable. Each boss now declares its group as an ordered stage table (`stages(species)` →
`List<Stage>` of `Stage(minPhase, skill, gate)`, gates `RANGE`/`UNSHIELDED`/`ALWAYS`), a new pure
`skillSet(species,phase)` returns the group a phase unlocks, and the offer gate is that table
trimmed to the phases reached and the gates met — so the offer gate and the execute gate read the
same source (the `NativeBosses.reach` pattern). Offered order and every number are byte-for-byte
unchanged; the headless count stays 68.

Staged boss bar (alpha.27) is done: the bar wore a bare `BossBarOverlay.PROGRESS` for every phase,
so apart from the `阶段 N/4` label it carried no phase information. A new pure `overlay(phase)` keeps
the fixed Dragon magenta colour but frays the notch pattern with the phase (`NOTCHED_6` → `NOTCHED_10`
→ `NOTCHED_12` → `NOTCHED_20`), and the de-duplication rule (never double up on Boss AI Tweaks' elder
bar) is now one pure mapping `barSource(species, tweaksLoaded, injectedFound)` → `BarSource{OWN,
REUSE,SKIP}` read by `updateBar`. Behaviour is byte-for-byte unchanged; the headless count stays 68.
Next on the visual track (AGENTS §7 order, slice 2): the data-driven cast/spell effect layer
(cast → release → impact pure mapping over vanilla particles/sound, reusing the `NativeCombatFx` style).

Next: (B2) class-independent behaviour — advance the 146 professions from routing prototypes to
independent skills. One hundred and sixty-six slices are done; the latest gives the lingering-zone
professions (毒/雾/沙/火/蛛网/霜/虚空) their own profile-authored cast reach instead of one shared
100-block reach. The per-slice
detail is no longer duplicated here — see [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md) /
[CHANGELOG.md](CHANGELOG.md).

Remaining slices: the rest of the 146 role-by-role. Re-run CI and verify on a real client/server
before any version bump.
