# Next task

Persistent independent escort seats landed: `SquadGoals.seat` derives a ledger-backed seat index from the captain's owned roles, and `SquadGoals.offset` turns it into distinct lateral escort positions so same-tactic members (e.g. vindicator `heavy`/`guard`, zombified_piglin `revenge`/`hunter`) never collapse onto one point. Role ownership and equipment are untouched. Covered by the `nativeEscortSeats` GameTest (22/22 GameTests pass); verify it in CI.

Next: keep escort seats stable across squad re-claims, then advance the documented P1 gaps, starting with world-Boss complete mechanics (mutant horde/revive synergy, bone-shield visuals, warden/elder full skill states).
