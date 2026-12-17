# Next task

Escort seats are now a fixed function of the species registry: `SquadGoals.seat(role, species)` derives a member's seat index from the registry order of its same-tactic roles, so it is identical every time it is queried and never moves when a same-tactic sibling (e.g. vindicator `heavy`/`guard`, zombified_piglin `revenge`/`hunter`) is released or re-claimed. `SquadGoals.offset` fans later seats out laterally so same-tactic members never collapse onto one point. Role ownership and equipment are untouched. Covered by the `nativeEscortSeats` GameTest (22/22 GameTests pass); verify it in CI.

Next: advance the documented P1 gaps, starting with world-Boss complete mechanics (mutant horde/revive synergy, bone-shield visuals, warden/elder full skill states).
