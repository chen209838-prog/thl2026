# Next task

Implementation history lives in [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md); the authoritative
acceptance checklist is [RELEASE_GATE.md](RELEASE_GATE.md). This file records only the next step.

Engineering quality (direction C) is done: GameTest structure shaping is shared through
`NativeTestSupport`, the CI GameTest check is derived from the sources, and the status docs no
longer restate each other's narratives.

Next: (D) performance — trim Boss particle/casting overhead and record a 100+ hostile-entity
baseline MSPT/TPS; then (B2) class-independent behaviour — advance the 146 professions from
routing prototypes to independent skills. Re-run CI and verify on a real client/server before any
version bump.
