# Native alpha.2 — region, equipment and bounded land squad execution

alpha.1 verified: https://github.com/chen209838-prog/thl2026/actions/runs/47446473692

Native lab remains opt-in via -Dtln.ci.nativeLab=true and blocked when KubeJS is loaded. The 146 role records are unchanged. Exact Overworld radial boundaries are ported from rc38 alpha.6's 00_tln_region_rules.js; outside 5000 equipment tier falls back to 1 as before. Nether/End retain biome weights. One-time gear planning and caps on newly managed mobs; skeleton crossbows use bows until dedicated Goal support exists. No added attribute multipliers. Role equipment drop chance zero; ordinary mob loot unchanged.

Only zombie/husk/skeleton/stray/bogged have automatic extra squad assembly in this stage. Captain is highlighted 30s, nighttime Overworld only, natural/chunk generation/patrol/structure eligible; no extra spawner/event squads. Max 64 persistent member seats, two nearby live squads, one pending entity per tick, 512 queue entries, no chunk loads; all-or-nothing placement and reservation rollback. Entity removal releases seats only on killed/discarded, never chunk unload. No replenishment. Other species are not yet migrated for squad placement. Native Goal/following, banners, periodic gear audit, conversion, combat skills and Bosses remain outstanding. Tests exercise actual gear and four-member zombie spawn; they do not assert full modpack compatibility or event hook activation.

No gun sound/reload listeners, breakable body parts or frozen corpses. Do not replace alpha.6 KubeJS or install this JAR into a production world.
