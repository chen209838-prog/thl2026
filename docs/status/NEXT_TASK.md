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

Next: (B2) class-independent behaviour — advance the 146 professions from routing prototypes to
independent skills. One hundred and sixty-six slices are done; the latest gives the lingering-zone
professions (毒/雾/沙/火/蛛网/霜/虚空) their own profile-authored cast reach instead of one shared
100-block reach. The per-slice
detail is no longer duplicated here — see [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md) /
[CHANGELOG.md](CHANGELOG.md).

Remaining slices: the rest of the 146 role-by-role. Re-run CI and verify on a real client/server
before any version bump.
