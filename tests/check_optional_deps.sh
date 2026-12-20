#!/usr/bin/env bash
# Pin the soft-dependency guard pattern so a future edit cannot silently turn the
# GeckoLib replaced-entity takeover back into a hard dependency (the regression
# alpha.21 fixed). The rule the mod promises: GeckoLib is declared *optional* in
# neoforge.mods.toml, and the client entry point that runs on every client is kept
# free of any GeckoLib import — it checks the opt-out switch and the ModList first,
# then delegates to the one class that is allowed to touch GeckoLib. This keeps a
# client without GeckoLib loadable and the vanilla undead renderers in place.
set -euo pipefail

root="${1:-.}"
toml="$root/neoforge/src/main/resources/META-INF/neoforge.mods.toml"
entry="$root/neoforge/src/main/java/dev/tln/ci/client/UndeadRigEvents.java"
renderers="$root/neoforge/src/main/java/dev/tln/ci/client/UndeadRenderers.java"

fail(){ echo "optional-dependency guard regression: $*" >&2; exit 1; }

[ -f "$toml" ] || fail "$toml not found"
[ -f "$entry" ] || fail "$entry not found"
[ -f "$renderers" ] || fail "$renderers not found"

# 1. GeckoLib is declared optional, never required.
grep -Eq 'modId[[:space:]]*=[[:space:]]*"geckolib"' "$toml" \
  || fail "neoforge.mods.toml has no geckolib dependency block"
awk '
  /^\[\[/ { inblock=0 }
  /modId[[:space:]]*=[[:space:]]*"geckolib"/ { inblock=1 }
  inblock && /type[[:space:]]*=[[:space:]]*"optional"/ { ok=1 }
  END { exit ok?0:1 }
' "$toml" || fail "geckolib must stay type=\"optional\" in neoforge.mods.toml"

# 2. The entry point keeps both guards: the opt-out switch and the ModList check.
grep -q 'tln.ci.undeadRig' "$entry" \
  || fail "UndeadRigEvents must keep the -Dtln.ci.undeadRig opt-out switch"
grep -q 'ModList.get().isLoaded("geckolib")' "$entry" \
  || fail "UndeadRigEvents must guard on the GeckoLib ModList presence"

# 3. The entry point never references a GeckoLib type directly.
if grep -Eq 'import[[:space:]]+software\.bernie' "$entry"; then
  fail "UndeadRigEvents must not import a GeckoLib type (it must load without GeckoLib)"
fi
grep -q 'UndeadRenderers.register' "$entry" \
  || fail "UndeadRigEvents must delegate registration to UndeadRenderers"

# 4. The delegated class is where the GeckoLib types actually live.
grep -Eq 'import[[:space:]]+software\.bernie' "$renderers" \
  || fail "UndeadRenderers must be the class that touches GeckoLib"

echo "TLN_OPTIONAL_DEPS_PASS"
