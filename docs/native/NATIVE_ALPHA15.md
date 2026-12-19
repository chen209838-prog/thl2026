# Native alpha.15 — The Hordes, first slice

Replacement track for Enhanced AI / Improved Mobs / The Hordes. This slice implements The Hordes on the native foundation: a midnight invasion cadence, a growing ring of hostiles, a bed lock while the wave is live and horde infection.

- **Schedule** — pure arithmetic on the raw day time (`day`/`timeOfDay`): a wave lands on a fixed cadence anchored at the tenth game day (`waveNight`/`waveIndex`), the period is tunable through `tln.ci.hordePeriod` (`period`), and the invasion only opens inside the midnight window `18000..23000` (`windowOpen`) so a restart at dawn never pours a wave into daylight.
- **Wave shape** — waves grow and widen then cap (`waveSize` 6→24, `ringRadius` 14→24), and the roster widens in three stages (`composition`: zombie → husk/skeleton → spider/creeper), so a late game never snowballs without bound.
- **Placement** — every horde mob is a vanilla spawn (`EntityType.spawn(..., MobSpawnType.EVENT)`) ringed around each overworld player, using only loaded surface (`hasChunkAt` + `getHeight(MOTION_BLOCKING_NO_LEAVES)`) and never forcing a chunk load; each is branded with `<TAG>` so a later kill can be attributed back to the horde.
- **Bed lock** — while an invasion is live (`invading`/`lockBeds`) every overworld bed reuses the vanilla `NOT_SAFE` problem (`sleep`); no problem is set outside the invasion.
- **Infection** — a horde undead that fells a villager raises a vanilla `ZombieVillager` that keeps the villager's data (`death`); nothing but the vanilla conversion entity is spawned.

It adds no base attribute and writes no damage of its own — the spawned mobs fight with their own vanilla AI, the bed lock only reuses the vanilla problem and the infection only spawns a vanilla entity. It is inert unless the opt-in lab is active (`tln.ci.nativeLab`, and the whole lab is disabled while KubeJS is present) and can be dropped independently with `tln.ci.disableHordes`.

New required GameTest `nativeHordeInvasion` asserts the schedule split, the cadence and numbering, the growth-then-cap shape, the widening roster, the midnight window, the invasion lock and its close, the horde brand on a fresh spawn and the profession-preserving infection. Role IDs and `roles.json` are unchanged (parity holds). No claim of passing until CI completes; RELEASE_GATE.md remains authoritative.
