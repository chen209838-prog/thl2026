# Native development state

2026-12-17: world-Boss complete mechanics advanced. Bone-shield visuals: NativeProjectileDefense.visual emits one orbiting shard per remaining layer on every boss tick. New elder `elder_ray` skill in NativeBossActions (mining-fatigue plus an ELECTRIC_SPARK beam, gated by tln.ci.elderUtility), offered by NativeBosses.options from phase 2. New nativeElderRay GameTest plus bone-shield visual assertions added; all 23 headless GameTests pass. Native attacks, revival and the Boss AI Tweaks bar untouched. CI re-run still required; RELEASE_GATE.md remains authoritative.

2026-12-17: escort seats made a fixed registry-derived function of (species, role); a member's escort position no longer shifts when a same-tactic sibling is released or re-claimed. nativeEscortSeats GameTest updated and all 22 headless GameTests pass. Role ownership, equipment and native combat untouched. CI re-run still required; RELEASE_GATE.md remains authoritative.

2026-12-17: persistent independent escort seats implemented in SquadGoals (ledger-backed seat index feeding a seat-aware offset); new nativeEscortSeats GameTest added and all 22 headless GameTests pass. Role ownership, equipment and native combat untouched. CI re-run still required; RELEASE_GATE.md remains authoritative.

2026-12-06: bounded guard target inheritance and regression assertions added. Baseline push CI runs 47543036589 and 47543036637 succeeded; new commit requires CI. No client or multiplayer validation claimed. RELEASE_GATE.md remains authoritative.
