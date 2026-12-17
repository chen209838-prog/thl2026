# Next task

World-Boss complete mechanics advanced. The mutant skeleton bone shield now has a persistent visual: `NativeProjectileDefense.visual` emits one orbiting shard per remaining layer on every boss tick, so players can read how many blocks are left. The elder guardian gained a distinct `elder_ray` skill in `NativeBossActions` (mining-fatigue effect plus an ELECTRIC_SPARK beam, gated by the `tln.ci.elderUtility` switch, no new projectile entity or terrain change), offered by `NativeBosses.options` from phase 2. Both are covered by the `nativeProjectileDefense` and new `nativeElderRay` GameTests; all 23 headless GameTests pass.

Next: continue the documented P1 gaps in the same area (mutant horde/revive synergy, warden full skill states, mutant snow-golem protection coverage), then re-run CI and verify on a real client/server before any version bump.
