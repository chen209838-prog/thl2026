# alpha.6 — bounded skills and projectile defense

Remote: `04_tln_combat_safety.js` and `tests/check_safety.js` contain the new independent policy and tests. Full integrated source is in the alpha.6 bundle and development ZIP. Local Node syntax and six test files pass; real NeoForge runtime is not tested.

Integrated local changes: range checks at cast and release, independent role/Boss toggles, poison/blindness/fire zones, water-only navigation with movement vectors, 3-charge temporary skeleton bone shield, snowball counter, and bounded interception of ordinary hostile arrows by mutant snow golems. Tridents, unknown projectiles and firearm-specific events excluded. No base stat or damage multiplier changes. All original dependency versions remain unchanged.

Release blockers: incomplete bespoke skills and Boss mechanisms, native Goal integration, full multiplayer/save compatibility, independent Java build and actual game runtime. Do not label alpha.6 a finished product.
