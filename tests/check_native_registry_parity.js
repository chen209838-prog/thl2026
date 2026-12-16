const fs=require('fs'),vm=require('vm'),assert=require('node:assert/strict');
const sandbox={global:{}};vm.runInNewContext(fs.readFileSync('kubejs/startup_scripts/01_tln_combat_roles.js','utf8'),sandbox);
const src=JSON.parse(JSON.stringify(sandbox.global.tlnCombatConfig));
const java=JSON.parse(fs.readFileSync('neoforge/src/main/resources/tln_combat_ci/roles.json','utf8'));
for(const k of ['roles','excluded','bosses','biomeTiers'])assert.deepEqual(java[k],src[k],k+' parity');
assert.equal(Object.values(java.roles).reduce((n,s)=>n+s.roles.length,0),146);
const matrix=JSON.parse(fs.readFileSync('SKILL_MATRIX.json','utf8')).visualDesign;
assert.equal(Object.keys(matrix.implemented).length,matrix.rolesImplemented,'implemented outfit count');
const textureRoot='neoforge/src/main/resources/assets/tln_combat_ci/textures/entity/role/';
function checkPng(path,width,height) {
    const data=fs.readFileSync(path);
    assert.equal(data.subarray(0,8).toString('hex'),'89504e470d0a1a0a',path+' PNG signature');
    assert.equal(data.toString('ascii',12,16),'IHDR',path+' PNG header');
    assert.equal(data.readUInt32BE(16),width,path+' width');
    assert.equal(data.readUInt32BE(20),height,path+' height');
}
const skins=new Set();
for (const [key, entry] of Object.entries(matrix.implemented)) {
    const [species,role]=key.split('/');
    assert.ok(java.roles[species]?.roles.some(row=>row.id===role),key+' registered role');
    const path=entry.texture ?? textureRoot+species.split(':')[1]+'_'+role+'.png';
    assert.ok(!skins.has(path),key+' unique skin');
    skins.add(path);
    checkPng(path,64,64);
}
checkPng(textureRoot+'drowned_armor_insignia.png',32,64*matrix.rolesImplemented);
for (const [species, roles] of Object.entries(matrix.colorRolesImplemented ?? {})) {
    assert.equal(new Set(roles).size,roles.length,species+' duplicate color role');
    for (const role of roles) {
        assert.ok(java.roles[species]?.roles.some(row=>row.id===role),species+'/'+role+' registered color role');
    }
}
console.log('TLN_NATIVE_REGISTRY_PARITY_PASS');
