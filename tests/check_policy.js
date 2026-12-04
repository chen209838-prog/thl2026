const assert=require('node:assert/strict');
require('../kubejs/startup_scripts/01_tln_combat_roles.js');
require('../kubejs/startup_scripts/02_tln_combat_policy.js');
const P=global.tlnCombatPolicy,R=global.tlnCombatConfig.roles;
class Tag {constructor(){this.d=new Map()}contains(k){return this.d.has(k)}size(){return this.d.size}getCompound(k){return this.d.get(k)||new Tag()}getString(k){return this.d.get(k)||''}put(k,v){this.d.set(k,v)}putString(k,v){this.d.set(k,v)}remove(k){this.d.delete(k)}}
const data=new Tag(),allowed=['assault','control','guard','breach'];
assert.equal(P.vacant(data,'old','guard'),false);
assert.equal(P.open(data,'a',1,new Tag()),true);
assert.equal(P.open(data,'b',1,new Tag()),false);
assert.equal(P.claim(data,'a','assault','m1',allowed),true);
assert.equal(P.claim(data,'a','assault','m2',allowed),false);
assert.equal(P.claim(data,'a','guard','m1',allowed),false);
assert.equal(P.claim(data,'a','captain','m2',allowed),false);
assert.equal(P.claim(data,'a','guard','a',allowed),false);
assert.equal(P.release(data,'a','assault','m2'),false);
assert.equal(P.transfer(data,'a','assault','m1','m3',allowed),true);
assert.equal(P.release(data,'a','assault','m1'),false);
assert.equal(P.vacant(data,'a','assault'),false);
assert.equal(P.release(data,'a','assault','m3'),true);
assert.equal(P.vacant(data,'a','assault'),true);
P.close(data,'a');assert.equal(P.vacant(data,'a','guard'),false);
assert.equal(P.open(data,'b',1,new Tag()),true);
for(const [from,to] of [['piglin','zombified_piglin'],['piglin_brute','zombified_piglin'],['hoglin','zoglin'],['husk','zombie'],['zombie','drowned'],['skeleton','stray']]){
 const a='minecraft:'+from,b='minecraft:'+to;
 const mapped=R[a].roles.map(r=>P.conversion(a,b,r.id,R[b]));
 assert.ok(mapped.every(Boolean),from);assert.equal(new Set(mapped.map(r=>r.id)).size,5,from);
}
assert.equal(P.conversion('minecraft:piglin','minecraft:zombified_piglin','crossbow',R['minecraft:zombified_piglin']).id,'hunter');
assert.equal(P.conversion('minecraft:hoglin','minecraft:zoglin','brood',R['minecraft:zoglin']).id,'shock');
assert.equal(P.conversion('minecraft:zombie','minecraft:drowned','invalid',R['minecraft:drowned']),null);
assert.equal(P.compatible('assault','suppress'),true);assert.equal(P.compatible('guard','medic'),true);assert.equal(P.compatible('sniper','breach'),false);
console.log('PASS: persistent slot policy, bounded ledger, ownership transfer, six conversion families and role synergy; no Minecraft runtime.');
