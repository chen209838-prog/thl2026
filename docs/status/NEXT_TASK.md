# Next task

Implementation history lives in [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md); the authoritative
acceptance checklist is [RELEASE_GATE.md](RELEASE_GATE.md). This file records only the next step.

Engineering quality (direction C) is done: GameTest structure shaping is shared through
`NativeTestSupport`, the CI GameTest check is derived from the sources, and the status docs no
longer restate each other's narratives.

Performance (direction D) is done for the code side: the every-mob tick hook no longer allocates,
and `nativeHostileLoad` records a repeatable 120-entity baseline. A real MSPT/TPS number still
needs a live dedicated-server run.

Next: (B2) class-independent behaviour — advance the 146 professions from routing prototypes to
independent skills (creeper/illusion/shulker et al.). Re-run CI and verify on a real client/server
before any version bump.
