# Native alpha.18 — siege mobility, non-melee evasion, faction targeting

Five native tracks in one slice, all authored as pure-function mappings plus a self-made `MOVE`
`Goal` so they can be asserted in a headless GameTest without a world.

- **Humanoid siege (`NativeSiege`)** — a profession-tagged humanoid leaps a 1–2 block gap toward its
  quarry instead of walking around it, and, when the quarry sits two or more blocks up behind a
  wall, a nearby same-faction mob on the ground acts as a shoulder it can haul itself up on
  (`setDeltaMovement(dir.x * climbPush, lift, dir.z * climbPush)`) — the "zombie-siege ladder". The
  gap and stack cadence, lift and reach are pure mappings (`leapGap`/`leapEvery`/`leapLift`/
  `stackLift`/`stackMax`/`climbPush`); the wall/gap/standable geometry is a thin world seam.
- **Non-melee evasion (`NativeEvasion`)** — a hit that is *not* a melee blow makes the mob strafe
  left/right for a short window, and a rapid *streak* of such hits makes it break for cover that
  breaks the attacker's line of sight. "Non-melee" is decided by the vanilla `DamageTypeTags.
  IS_PROJECTILE` / `IS_EXPLOSION` tags first, so arrows, firearm rounds and blasts all count; a body
  blow (`getDirectEntity() instanceof LivingEntity`) is melee; environmental damage (fall, fire,
  drowning) has no attacker and is ignored. The cover-seeking `Goal` is added at priority 4 — below
  the profession manoeuvre goal — so a role ability always overrides the dodge.
- **Faction targeting (`NativeRoleHooks.changeTarget`)** — a native role refuses to acquire a target
  in its own faction: a skeleton that clips a zombie no longer draws its aggro. `NativeSkills.
  allied(a, b)` combines vanilla `isAlliedTo` with a shared-faction check, and the new
  `LivingChangeTargetEvent` listener cancels the retarget for same-faction pairs while leaving a
  genuine enemy and an unmanaged mob untouched.
- **Sustained shield (`NativeSkills`)** — a shield-bearing role keeps its guard up toward its target
  continuously (`setLookAt` + `startUsingItem(OFF_HAND)` every tick while the brace is live) instead
  of a one-off raise, and exposes `casting()` / `guarding()` so the evasion goal can stand down while
  a profession ability or a brace is active.
- **Fire control (`NativeFireControl`)** — a disciplined archer holds an arced shot when a
  same-faction ally stands in the shot's corridor/band (a pure `blocks(a, b, p, corridor, band)`
  point-to-segment test) and looses only when the lane is clear, so it stops lobbing arrows onto its
  own line.

New GameTests: `nativeSiegeLeapStack`, `nativeEvasionDodge`, `nativeFireControl`,
`nativeFactionTargets`. The headless suite now reports 64/64 `TLN_GAMETEST_PASS`.
