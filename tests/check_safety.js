const assert=require('node:assert/strict');require('../kubejs/startup_scripts/04_tln_combat_safety.js');const S=global.tlnCombatSafety;
assert.equal(S.permits('pull',16),true);assert.equal(S.permits('pull',17),false);assert.equal(S.permits('pull',NaN),false);assert.equal(S.permits('unknown',1),false);
assert.equal(S.enabled('role',{skills:false,bossSkills:true}),false);assert.equal(S.enabled('boss',{skills:false,bossSkills:true}),true);
assert.equal(S.zone('poison_zone'),'poison');assert.equal(S.zone('sand_zone'),'blindness');assert.equal(S.zone('fire_zone'),'fire');assert.equal(S.zone('web_zone'),'slow');
assert.equal(S.arrow('minecraft:arrow'),true);assert.equal(S.arrow('minecraft:spectral_arrow'),true);assert.equal(S.arrow('minecraft:trident'),false);assert.equal(S.arrow('mod:bullet'),false);
assert.equal(S.friendly('minecraft:villager'),true);assert.equal(S.friendly('minecraft:zombie'),false);assert.equal(S.shieldCharges(9,100,10),3);assert.equal(S.shieldCharges(3,100,100),0);
assert.equal(S.side('aaaa'),1);assert.equal(S.side('aaab'),-1);
assert.ok(S.vector('water_retreat',10,1,0,1).x<0);assert.ok(S.vector('water_flank',10,0,0,-1).z<0);assert.equal(S.vector('water_cover',10,0,0,1).x,0);assert.equal(S.vector('air_cover',0,0,0,1),null);
console.log('PASS alpha.6 pure safety, zone, arrow and movement policy.');
