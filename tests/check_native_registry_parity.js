const fs=require('fs'),vm=require('vm'),assert=require('node:assert/strict');
const sandbox={global:{}};vm.runInNewContext(fs.readFileSync('kubejs/startup_scripts/01_tln_combat_roles.js','utf8'),sandbox);
const src=JSON.parse(JSON.stringify(sandbox.global.tlnCombatConfig));
const java=JSON.parse(fs.readFileSync('neoforge/src/main/resources/tln_combat_ci/roles.json','utf8'));
for(const k of ['roles','excluded','bosses','biomeTiers'])assert.deepEqual(java[k],src[k],k+' parity');
assert.equal(Object.values(java.roles).reduce((n,s)=>n+s.roles.length,0),146);
console.log('TLN_NATIVE_REGISTRY_PARITY_PASS');
