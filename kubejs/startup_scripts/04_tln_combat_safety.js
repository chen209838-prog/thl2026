// alpha.6: bounded skill execution, differentiated zone effects, projectile protection policy.
;(function () {
  var limits={pull:[0,16],shield:[0,100],advance:[4,100],dust_advance:[9,100],flank:[16,196],retreat:[0,64],cover:[25,256],repel:[0,64],weakness:[0,64],slow:[0,64],mark:[0,256],rally:[0,256],charge_power:[0,144],teleport_flank:[9,144],breach:[9,100],decoy:[9,144],bone_shield:[0,256]}
  function permits(name,dist){var b=limits[name]||(/_zone$/.test(name)?[0,100]:/^(water|air)_/.test(name)?[0,256]:null);return !!b&&Number.isFinite(dist)&&dist>=b[0]&&dist<=b[1]}
  function enabled(kind,c){return kind==='boss'?!!c.bossSkills:!!c.skills}
  function zone(name){switch(name){case 'poison_zone':return 'poison';case 'mist_zone':return 'weakness';case 'sand_zone':return 'blindness';case 'fire_zone':return 'fire';default:return 'slow'}}
  function arrow(id){return id==='minecraft:arrow'||id==='minecraft:spectral_arrow'}
  function friendly(id){return ['minecraft:player','minecraft:villager','minecraft:iron_golem','minecraft:snow_golem','mutantmonsters:mutant_snow_golem'].indexOf(id)>=0}
  function shieldCharges(charges,until,now){return now<until?Math.max(0,Math.min(3,charges)):0}
  function side(uuid){var n=0;for(var i=0;i<uuid.length;i++)n=(n+uuid.charCodeAt(i))%2;return n===0?1:-1}
  function vector(name,dx,dy,dz,side){var len=Math.sqrt(dx*dx+dy*dy+dz*dz),h=Math.sqrt(dx*dx+dz*dz);if(len<.1)return null;var retreat=name.indexOf('retreat')>=0,flank=name.indexOf('flank')>=0,cover=name.indexOf('cover')>=0,sign=retreat?-1:1,forward=flank?1:cover?0:2,lateral=flank?2:cover?2:0;return {x:dx/len*forward*sign-(h>.1?dz/h*lateral*side:0),y:Math.max(-1,Math.min(1,dy/len*2))*sign,z:dz/len*forward*sign+(h>.1?dx/h*lateral*side:0)}}
  global.tlnCombatSafety={permits:permits,enabled:enabled,zone:zone,arrow:arrow,friendly:friendly,shieldCharges:shieldCharges,side:side,vector:vector}
})()
