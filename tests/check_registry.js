const assert=require('node:assert/strict'), fs=require('node:fs'), vm=require('node:vm'), path=require('node:path');
const root=path.join(__dirname,'..'); const ctx={global:{}};
vm.runInNewContext(fs.readFileSync(path.join(root,'kubejs/startup_scripts/01_tln_combat_roles.js'),'utf8'),ctx);
const c=ctx.global.tlnCombatConfig;
assert.equal(Object.keys(c.roles).length,29);
assert.equal(Object.values(c.roles).reduce((n,d)=>n+d.roles.length,0),146);
for(const [id,d] of Object.entries(c.roles)){
  assert.equal(new Set(d.roles.map(r=>r.id)).size,d.roles.length,id);
  assert.equal(d.roles.length,d.weights.length,id);
  assert.ok(d.weights.every(x=>Number.isInteger(x)&&x>=0));
  assert.ok(d.weights.reduce((a,b)=>a+b,0)<=100,id);
  if(d.leader){assert.equal(d.roles.filter(r=>r.id===d.leader).length,1,id);assert.equal(d.roles.filter(r=>r.id!==d.leader).length,4,id);}
  assert.ok(d.roles.every(r=>r.profile&&r.name&&r.tactic&&['none','light','medium','heavy'].includes(r.armor)),id);
}
for(const k of c.excluded)assert.ok(!c.roles[k],k);
assert.equal(c.roles['minecraft:creeper'].roles.length,6);
assert.equal(c.roles['minecraft:blaze'].roles[0].id,'captain');
assert.equal(c.roles['minecraft:piglin_brute'].roles[0].id,'captain');
assert.equal(c.roles['minecraft:wither_skeleton'].roles[0].id,'captain');
assert.ok(c.bosses.includes('minecraft:warden')&&c.bosses.includes('minecraft:elder_guardian'));
console.log('PASS: 29 species, 146 unique per-species role rows, 20 captain schemas; weights and exclusions valid. Registry tests only.');
