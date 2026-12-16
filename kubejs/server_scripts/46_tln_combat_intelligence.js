// TLN Combat Intelligence alpha.6. Experimental KubeJS module; no base attribute writes.
;(() => {
  var C=global.tlnCombatConfig, Policy=global.tlnCombatPolicy, Tactical=global.tlnCombatTactics, Safety=global.tlnCombatSafety
  if(!C)return
  if(!Policy||!Tactical||!Safety){console.error('[TLN-CI alpha6] missing startup policy; restart with all startup scripts');return}
  if(!C.enabled){var stale=[];NativeEvents.onEvent(Java.loadClass('net.neoforged.neoforge.event.entity.EntityJoinLevelEvent'),e=>{if(!e.getLevel().isClientSide()&&e.getEntity().getTags().contains('tln_ci_banner_display'))stale.push(e.getEntity())});ServerEvents.tick(e=>{stale.splice(0,64).forEach(x=>{if(!x.isRemoved())x.discard()})});return}
  var Reg=Java.loadClass('net.minecraft.core.registries.BuiltInRegistries')
  var RL=Java.loadClass('net.minecraft.resources.ResourceLocation')
  var Spawn=Java.loadClass('net.minecraft.world.entity.MobSpawnType')
  var Hook=Java.loadClass('net.neoforged.neoforge.event.EventHooks')
  var Mob=Java.loadClass('net.minecraft.world.entity.Mob')
  var Pos=Java.loadClass('net.minecraft.core.BlockPos')
  var FluidTags=Java.loadClass('net.minecraft.tags.FluidTags')
  var Direction=Java.loadClass('net.minecraft.core.Direction')
  var Slots=Java.loadClass('net.minecraft.world.entity.EquipmentSlot')
  var Stack=Java.loadClass('net.minecraft.world.item.ItemStack')
  var Effect=Java.loadClass('net.minecraft.world.effect.MobEffectInstance')
  var Effects=Java.loadClass('net.minecraft.world.effect.MobEffects')
  var BossBar=Java.loadClass('net.minecraft.server.level.ServerBossEvent')
  var Color=Java.loadClass('net.minecraft.world.BossEvent$BossBarColor')
  var Overlay=Java.loadClass('net.minecraft.world.BossEvent$BossBarOverlay')
  var Text=Java.loadClass('net.minecraft.network.chat.Component')
  var Final=Java.loadClass('net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent')
  var Join=Java.loadClass('net.neoforged.neoforge.event.entity.EntityJoinLevelEvent')
  var Leave=Java.loadClass('net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent')
  var Nbt=Java.loadClass('net.minecraft.nbt.CompoundTag'), TagParser=Java.loadClass('net.minecraft.nbt.TagParser')
  var P='tln_ci1_', M=new Map(), B=new Map(), pendingKeys=new Set(), queue=[], seq=0, tick=0, stage=0, errors=0
  var arm=[Slots.HEAD,Slots.CHEST,Slots.LEGS,Slots.FEET], suffix=['helmet','chestplate','leggings','boots']
  var armorProb=[[.2,.1,.1,.1],[.4,.3,.25,.25],[.6,.5,.45,.45],[.85,.75,.7,.7],[1,1,1,1]]
  var quality=[[80,18,2],[65,30,5],[45,40,15],[25,45,30],[10,40,50]]
  var mats=[['wooden','stone','iron'],['stone','iron','diamond'],['iron','diamond','netherite']]
  var armorMats=[['leather','chainmail','iron'],['chainmail','iron','diamond'],['iron','diamond','netherite']]
  function warn(where,e){if(errors++<30)console.error('[TLN-CI alpha6] '+where+': '+e)}
  function id(m){return String(Reg.ENTITY_TYPE.getKey(m.getEntityType()))}
  function key(m){try{return String(m.getUUID())}catch(e){return String(m.getUuid())}}
  function levelOf(m){try{return m.level()}catch(e){return m.level}}
  function pd(m){return m.getPersistentData()}
  function dim(l){try{return String(l.dimension().location())}catch(e){return String(l.dimension)}}
  function valid(m){return m&&!m.isRemoved()&&m.isAlive()&&m.isAddedToLevel()}
  function same(a,b){return dim(levelOf(a))===dim(levelOf(b))}
  function role(m){var d=C.roles[id(m)];if(!d)return null;var k=pd(m).getString(P+'role');return d.roles.find(x=>x.id===k)||null}
  function choose(d){var x=Math.random()*100;for(var i=0;i<d.roles.length;i++){x-=d.weights[i];if(x<0)return d.roles[i]}return null}
  function rank(l,m){var d=dim(l);if(d==='minecraft:overworld'){var n=global.tlnRegionTier(m.getX(),m.getZ());return n<0?1:n+1}if(d==='minecraft:the_nether'||d==='minecraft:the_end'){var opt=l.getBiome(m.blockPosition()).unwrapKey();return opt.isPresent()?(C.biomeTiers[String(opt.get().location())]||1):1}return 1}
  function record(m,r,t,s,leader,extra){var p=pd(m);p.putString(P+'role',r.id);p.putString(P+'tactic',r.tactic);p.putInt(P+'tier',t);p.putInt(P+'stage',s);p.putString(P+'leader',leader||'');p.putBoolean(P+'extra',!!extra);m.addTag('tln_ci_role_'+r.id);m.addTag('tln_ci_managed')}
  function index(m){M.set(key(m),m)}
  function enqueue(m){var k=key(m);if(queue.length<512&&!pendingKeys.has(k)){pendingKeys.add(k);queue.push({m:m,k:k,due:tick+4})}}
  NativeEvents.onEvent(Final,e=>{try{
    var m=e.getEntity(),d=C.roles[id(m)];if(!d||levelOf(m).isClientSide()||pd(m).contains(P+'role')||pd(m).getBoolean(P+'ordinary'))return
    var reason=String(e.getSpawnType());if(reason!=='NATURAL'&&reason!=='CHUNK_GENERATION'&&reason!=='PATROL'&&reason!=='STRUCTURE'&&reason!=='SPAWNER'&&reason!=='TRIAL_SPAWNER'&&reason!=='EVENT'&&!(reason==='MOB_SUMMONED'&&id(m)==='minecraft:vex'))return
    var r=choose(d);try{if(r&&m.isBaby()&&r.id===d.leader)r=null}catch(ignore){}
    // Only natural/structure leaders are eligible for additional members; spawners/raids remain bounded by original rules.
    try{stage=Math.max(stage,Math.min(2,levelOf(m).getServer().persistentData.getInt(P+'world_stage')))}catch(ignore){}
    var tier=rank(levelOf(m),m);if(!r){var op=pd(m);op.putBoolean(P+'ordinary',true);op.putInt(P+'tier',tier);op.putInt(P+'stage',stage);op.putBoolean(P+'initialized',true);return}record(m,r,tier,stage,'',false)
    pd(m).putBoolean(P+'eligible',reason==='NATURAL'||reason==='CHUNK_GENERATION'||reason==='PATROL'||reason==='STRUCTURE')
  }catch(e){warn('finalize',e)}})
  NativeEvents.onEvent(Join,e=>{try{var m=e.getEntity();if(e.getLevel().isClientSide())return;if(m.getTags().contains('tln_ci_banner_display')){if(!creatingFlags.has(key(m)))staleDisplays.push(m);return}if(!(m instanceof Mob))return;var i=id(m);if(i==='mutantmonsters:mutant_snow_golem')snow.set(key(m),m);if(C.bosses.indexOf(i)>=0)B.set(key(m),{m:m,bar:null});if(!pd(m).contains(P+'role')&&!pd(m).getBoolean(P+'ordinary'))return;index(m);if(!pd(m).getBoolean(P+'initialized')&&!pd(m).getBoolean(P+'failed'))enqueue(m)}catch(e){warn('join',e)}})
  function worldData(m){return levelOf(m).getServer().persistentData}
  // A persistent manifest reserves each role even when its member is in an unloaded chunk.
  // Legacy captains without a manifest retain followers but cannot recruit unknown vacant slots.
  function allowedSlots(d){return d.roles.filter(r=>r.id!==d.leader).map(r=>r.id)}
  function readSlots(m){return worldData(m).getCompound(P+'squad_slots_v4')}
  function saveSlots(m,data){worldData(m).put(P+'squad_slots_v4',data)}
  function openSlots(m){var data=readSlots(m),ok=Policy.open(data,key(m),2048,new Nbt());if(ok)saveSlots(m,data);return ok}
  function reserveSlot(m,leader,r,d){var data=readSlots(m),ok=Policy.claim(data,leader,r,key(m),allowedSlots(d));if(ok)saveSlots(m,data);return ok}
  function freeSlot(m){var p=pd(m),leader=p.getString(P+'leader');if(!leader||leader===key(m))return;var data=readSlots(m);if(Policy.release(data,leader,p.getString(P+'role'),key(m)))saveSlots(m,data)}
  function closeSlots(m){var data=readSlots(m);Policy.close(data,key(m));saveSlots(m,data)}
  function deadRecord(m,k){if(!C.squadMemory||!k)return;var data=worldData(m),all=data.getCompound(P+'dead_leaders');if(all.size()>=C.maxDeadLeaderRecords&&!all.contains(k)){warn('leader ledger full',k);return}all.putLong(k,clock(m));data.put(P+'dead_leaders',all)}
  function knownDead(m,k){try{return !!(C.squadMemory&&k&&worldData(m).getCompound(P+'dead_leaders').contains(k))}catch(e){warn('leader ledger read',e);return false}}
  function retire(m){var k=key(m);try{deadRecord(m,k);closeSlots(m)}catch(e){warn('leader ledger write',e)}M.forEach(x=>{if(x!==m&&pd(x).getString(P+'leader')===k)pd(x).putString(P+'leader','')})}
  NativeEvents.onEvent(Leave,e=>{try{var m=e.getEntity(),k=key(m);if(levelOf(m).isClientSide())return;if(m instanceof Mob){var why=String(m.getRemovalReason());if(why==='KILLED'||why==='DISCARDED'){if(m.getTags().contains('tln_ci_captain'))retire(m);else if(pd(m).contains(P+'role'))freeSlot(m)}}M.delete(k);snow.delete(k);active.delete(k);guarding.delete(k);var flag=banners.get(k);if(flag){banners.delete(k);flag.discard()}var b=B.get(k);if(b&&b.bar)b.bar.removeAllPlayers();B.delete(k)}catch(e){warn('leave',e)}})
  // Conversions keep compatible role and original cap; no fresh equipment or squad spawn.
  try{var conversion=Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingConversionEvent$Post')
  NativeEvents.onEvent(conversion,e=>{try{
    if(!C.conversion)return;var a=e.getEntity(),b=e.getOutcome();if(!(a instanceof Mob)||!(b instanceof Mob)||levelOf(a).isClientSide())return;
    var p=pd(a),old=role(a),d=C.roles[id(b)];if(!d||(!old&&!p.getBoolean(P+'ordinary')))return;
    var q=pd(b),r=old?Policy.conversion(id(a),id(b),old.id,d):null,previous=q.getString(P+'role');
    if(previous)b.removeTag('tln_ci_role_'+previous);b.removeTag('tln_ci_managed');b.removeTag('tln_ci_captain');q.remove(P+'role');q.remove(P+'tactic');q.remove(P+'ordinary');q.remove(P+'leader');q.remove(P+'squad_live');
    if(!r||(r.id===d.leader&&b.isBaby())){q.putBoolean(P+'ordinary',true);q.putInt(P+'stage',p.getInt(P+'stage'));q.putInt(P+'tier',p.getInt(P+'tier'));q.putBoolean(P+'extra',p.getBoolean(P+'extra'));if(old){if(a.getTags().contains('tln_ci_captain'))retire(a);else freeSlot(a)}}
    else{record(b,r,p.getInt(P+'tier'),p.getInt(P+'stage'),'',p.getBoolean(P+'extra'));
      if(r.id===d.leader){b.addTag('tln_ci_captain');q.putString(P+'leader',key(b));openSlots(b);if(a.getTags().contains('tln_ci_captain'))retire(a)}
      else if(id(a)===id(b)){var leader=p.getString(P+'leader'),data=readSlots(a);if(Policy.transfer(data,leader,r.id,key(a),key(b),allowedSlots(d))){saveSlots(a,data);q.putString(P+'leader',leader)}else freeSlot(a)}
      else freeSlot(a)
    }
    q.remove(P+'equip_audit');q.putBoolean(P+'eligible',false);q.putBoolean(P+'assembled',true);q.putBoolean(P+'initialized',true);index(b)
  }catch(err){warn('conversion',err)}})}catch(err){warn('conversion hook',err)}
  function qroll(t){var w=quality[t-1],n=Math.random()*100;return n<w[0]?0:n<w[0]+w[1]?1:2}
  function item(name){return new Stack(Reg.ITEM.get(RL.parse('minecraft:'+name)))}
  function equip(m,slot,name){m.setItemSlot(slot,name?item(name):Stack.EMPTY);m.setDropChance(slot,0.0)}
  function weapon(name,s,t){if(!name)return '';if(['sword','axe','pickaxe','shovel'].indexOf(name)>=0)return mats[s][qroll(t)]+'_'+name;if(name==='trident'&&s===0)return mats[s][qroll(t)]+'_sword';if(name.indexOf('golden_')===0&&s===0)return 'iron_'+name.slice(7);return name}
  function equipment(m,r){if(!C.equipment||r.armor==='none')return;var p=pd(m),s=Math.max(0,Math.min(2,p.getInt(P+'stage'))),t=Math.max(1,Math.min(5,p.getInt(P+'tier')))
    // Non-native skeleton crossbows disabled until ranged Goal integration is verified. Natural pillagers keep native crossbows.
    equip(m,Slots.MAINHAND,weapon(r.main,s,t));equip(m,Slots.OFFHAND,weapon(r.off,s,t))
    for(var i=0;i<4;i++){var chance=armorProb[t-1][i],q=qroll(t);if(r.armor==='light')q=Math.min(q,1);if(r.armor==='heavy')chance=Math.min(1,chance+.18);if(r.armor==='light')chance*=.75;equip(m,arm[i],Math.random()<chance?armorMats[s][q]+'_'+suffix[i]:'')}
    m.setCanPickUpLoot(false)
  }
  function nearbyCount(m){var n=0,all=0;M.forEach(x=>{if(!valid(x)||!pd(x).getBoolean(P+'extra'))return;all++;if(same(m,x)&&m.distanceToSqr(x)<=C.localMemberRadius*C.localMemberRadius)n++});return [n,all]}
  function findSpots(m,d,count){var l=levelOf(m),spots=[],tries=0;while(spots.length<count&&tries++<96){var a=Math.random()*Math.PI*2,dist=2.5+Math.random()*5, x=Math.floor(m.getX()+Math.cos(a)*dist)+.5,z=Math.floor(m.getZ()+Math.sin(a)*dist)+.5,y=Math.floor(m.getY())+Math.floor(Math.random()*3)-1;var pos=Pos.containing(x,y,z);if(!l.hasChunkAt(pos)||!l.hasChunkAt(pos.below()))continue;if(dim(l)==='minecraft:overworld'&&global.tlnRegionTier(x,z)<0)continue;var state=l.getBlockState(pos);if(d.water){if(!state.getFluidState().is(FluidTags.WATER))continue}else{if(!state.isAir()||!l.getBlockState(pos.above()).isAir()||!l.getBlockState(pos.below()).isFaceSturdy(l,pos.below(),Direction.UP))continue}if(spots.some(p=>Math.abs(p[0]-x)<1.5&&Math.abs(p[2]-z)<1.5))continue;spots.push([x,y,z])}return spots}
  function squad(m,r,d){var p=pd(m);if(!C.squads||!p.getBoolean(P+'eligible')||p.getBoolean(P+'assembled')||p.getBoolean(P+'extra'))return
    p.putBoolean(P+'assembled',true) // once only, including a failed safety check
    if(!openSlots(m)){warn('squad manifest budget',key(m));return}
    if(id(m)==='minecraft:shulker'||id(m)==='minecraft:breeze')return // dedicated attachment / trial adapter pending
    var l=levelOf(m);if(dim(l)==='minecraft:overworld'&&Number(l.getDayTime())%24000<12000)return
    var roles=d.roles.filter(x=>x.id!==d.leader),n=nearbyCount(m),leaders=0
    M.forEach(x=>{if(x!==m&&valid(x)&&same(m,x)&&x.distanceToSqr(m)<=C.localMemberRadius*C.localMemberRadius&&pd(x).getBoolean(P+'squad_live'))leaders++})
    if(n[1]+roles.length>C.globalMemberLimit||leaders>=C.localSquadLimit)return
    var spots=findSpots(m,d,roles.length);if(spots.length!==roles.length)return
    var made=[];try{
      for(var i=0;i<roles.length;i++){var x=m.getEntityType().create(l),v=spots[i];if(!x)throw Error('create failed');made.push(x);x.moveTo(v[0],v[1],v[2],m.getYRot(),0);if(!l.noCollision(x)||!l.getWorldBorder().isWithinBounds(x.blockPosition()))throw Error('collision/border');record(x,roles[i],p.getInt(P+'tier'),p.getInt(P+'stage'),key(m),true);if(!reserveSlot(x,key(m),roles[i].id,d))throw Error('slot reservation failed');Hook.finalizeMobSpawn(x,l,l.getCurrentDifficultyAt(x.blockPosition()),Spawn.MOB_SUMMONED,null);if(x.isBaby()&&typeof x.setBaby==='function')x.setBaby(false);if(x.isSpawnCancelled())throw Error('spawn cancelled');if(!l.addFreshEntity(x))throw Error('join cancelled')}
      p.putBoolean(P+'squad_live',true);console.info('[TLN-CI] squad '+id(m)+' '+key(m)+' members='+made.length)
    }catch(e){made.forEach(x=>{try{freeSlot(x);x.discard()}catch(ignore){}});warn('squad rolled back',e)}
  }
  function init(m){if(!valid(m))return;var p=pd(m);if(p.getBoolean(P+'initialized')||p.getBoolean(P+'failed'))return;var r=role(m),d=C.roles[id(m)];if(!r||!d)return;if(r.id===d.leader&&m.isBaby()){m.removeTag('tln_ci_role_'+r.id);m.removeTag('tln_ci_managed');p.remove(P+'role');M.delete(key(m));return}equipment(m,r);
    if(r.id===d.leader&&!(m.isBaby())){m.addTag('tln_ci_captain');m.addEffect(new Effect(Effects.GLOWING,600,0,false,false,true));p.putString(P+'leader',key(m));openSlots(m);squad(m,r,d)}p.putBoolean(P+'initialized',true)
  }
  var undead=['mutantmonsters:mutant_zombie','mutantmonsters:mutant_skeleton','minecraft:zombie','minecraft:husk','minecraft:zombie_villager','minecraft:skeleton','minecraft:stray','minecraft:bogged','minecraft:spider','minecraft:cave_spider','minecraft:creeper']
  var raiders=['minecraft:pillager','minecraft:vindicator','minecraft:evoker','minecraft:vex','minecraft:ravager']
  function faction(m){var x=id(m);if(x==='minecraft:witch'){try{return m.hasActiveRaid()?'raid':'undead'}catch(ignore){return 'witch'}}if(undead.indexOf(x)>=0)return 'undead';if(raiders.indexOf(x)>=0)return 'raid';if(x==='minecraft:piglin'||x==='minecraft:piglin_brute')return 'piglin';if(x==='minecraft:wither_skeleton'||x==='minecraft:blaze')return 'nether_undead';if(x==='minecraft:elder_guardian'||x==='minecraft:guardian')return 'temple';if(x==='minecraft:drowned')return 'drowned';return x}
  function allied(a,b){if(!a||!b)return false;if(a===b)return true;if(a.isAlliedTo&&a.isAlliedTo(b))return true;var x=id(a),y=id(b);if(x==='minecraft:zoglin'||y==='minecraft:zoglin')return x===y&&pd(a).getString(P+'leader')!==''&&pd(a).getString(P+'leader')===pd(b).getString(P+'leader');if(x==='minecraft:enderman'||y==='minecraft:enderman')return x===y;return faction(a)===faction(b)}
  function target(m){var t=m.getTarget();return t&&t.isAlive()&&!t.isRemoved()&&same(m,t)?t:null}
  function control(m,t){if(!current(m,t,true))return;var p=pd(m),v=pd(t),now=Number(levelOf(m).getGameTime());if(now<p.getLong(P+'skill_next')||now<v.getLong(P+'control_until'))return
    if(C.bosses.indexOf(id(t))>=0||id(t)==='minecraft:ender_dragon'||id(t)==='minecraft:wither')return
    if(t.addEffect(new Effect(Effects.MOVEMENT_SLOWDOWN,40,0,false,true,true))){p.putLong(P+'skill_next',now+240);v.putLong(P+'control_until',now+100)}
  }
  function medic(m){var now=Number(levelOf(m).getGameTime()),p=pd(m);if(now<p.getLong(P+'skill_next'))return;var best=null,ratio=1
    neighbors(m,8,x=>{if(x===m||!valid(x)||bossImmune(x)||!same(m,x)||!allied(m,x)||m.distanceToSqr(x)>64||!m.hasLineOfSight(x))return;var q=x.getHealth()/x.getMaxHealth();if(q<ratio&&q<.75){best=x;ratio=q}})
    if(best){best.heal(2.0);p.putLong(P+'skill_next',now+240)}
  }
  // alpha.3: utility skills; no new damage, attribute or spawn multiplier writes.
  var Living=Java.loadClass('net.minecraft.world.entity.LivingEntity')
  var Hand=Java.loadClass('net.minecraft.world.InteractionHand')
  var Particles=Java.loadClass('net.minecraft.core.particles.ParticleTypes')
  var active=new Map(), guarding=new Map(), grid=new Map(), zones=[], banners=new Map(), staleDisplays=[], creatingFlags=new Set(), snow=new Map(), roster=new Map()
  function clock(m){return Number(levelOf(m).getGameTime())}
  function ready(m,k){return clock(m)>=pd(m).getLong(P+k)}
  function cd(m,k,n){pd(m).putLong(P+k,clock(m)+n)}
  function cell(m,x,z){return dim(levelOf(m))+'/'+x+'/'+z}
  function rebuildGrid(){grid=new Map();function add(m){if(!valid(m))return;var k=cell(m,Math.floor(m.getX()/16),Math.floor(m.getZ()/16));if(!grid.has(k))grid.set(k,[]);grid.get(k).push(m)}M.forEach(add);B.forEach(b=>add(b.m))}
  function neighbors(m,r,fn){var x=Math.floor(m.getX()/16),z=Math.floor(m.getZ()/16),n=Math.ceil(r/16);for(var i=-n;i<=n;i++)for(var j=-n;j<=n;j++){var a=grid.get(cell(m,x+i,z+j));if(a)for(var q=0;q<a.length;q++){var v=a[q];if(v!==m&&valid(v)&&same(m,v)&&m.distanceToSqr(v)<=r*r)fn(v)}}}
  function opponent(m,t,los){if(!valid(m)||!t||!(t instanceof Living)||!t.isAlive()||t.isRemoved()||!same(m,t)||allied(m,t)||m.isAlliedTo(t))return false;try{if(t.isSpectator()||t.isCreative&&t.isCreative())return false}catch(ignore){}return (!los||m.hasLineOfSight(t))&&m.canAttack(t)}
  function current(m,t,los){var v=target(m);return v&&key(v)===key(t)&&opponent(m,t,los)}
  function bossImmune(t){return C.bosses.indexOf(id(t))>=0||id(t)==='minecraft:ender_dragon'||id(t)==='minecraft:wither'}
  function debuff(m,t,effect,duration){if(!current(m,t,true)||bossImmune(t)||!ready(t,'control_until'))return false;var ok=t.addEffect(new Effect(effect,duration,0,false,true,true));if(ok)cd(t,'control_until',100);return ok}
  function tell(m,particle){try{levelOf(m).sendParticles(particle,m.getX(),m.getY()+m.getBbHeight()*.65,m.getZ(),12,.5,.35,.5,.02)}catch(e){warn('particle',e)}}
  function step(m,t,dist,away,side){var dx=t.getX()-m.getX(),dz=t.getZ()-m.getZ(),len=Math.sqrt(dx*dx+dz*dz);if(len<.01)return false;var x=m.getX()+dx/len*dist*(away?-1:1)-dz/len*side,z=m.getZ()+dz/len*dist*(away?-1:1)+dx/len*side;var l=levelOf(m);if(!l.hasChunkAt(Pos.containing(x,m.getY(),z)))return false;return m.getNavigation().moveTo(x,m.getY(),z,1.0)}
  function isShield(m){return String(Reg.ITEM.getKey(m.getOffhandItem().getItem()))==='minecraft:shield'}
  function shield(m,t){if(!isShield(m)||!current(m,t,true)||m.isUsingItem())return; m.getLookControl().setLookAt(t);m.startUsingItem(Hand.OFF_HAND);guarding.set(key(m),{m:m,due:tick+20})}
  function releaseGuard(g){if(valid(g.m)&&g.m.isUsingItem()&&g.m.getUsedItemHand()===Hand.OFF_HAND&&isShield(g.m))g.m.stopUsingItem()}
  function guardTick(){guarding.forEach((g,k)=>{if(tick>=g.due||!valid(g.m)){try{releaseGuard(g)}catch(err){warn('shield release',err)}guarding.delete(k)}})}
  function bestAlly(m,r,filter){var best=null,bd=r*r;neighbors(m,r,x=>{if(!allied(m,x)||!filter(x)||!m.hasLineOfSight(x))return;var d=m.distanceToSqr(x);if(d<bd){best=x;bd=d}});return best}
  // Exact role-specific overrides first; generic tactics remain fallback for compatible ground units.
  var air=['minecraft:ghast','minecraft:blaze','minecraft:vex','minecraft:guardian','minecraft:shulker','minecraft:breeze','minecraft:magma_cube','minecraft:ravager','minecraft:piglin','minecraft:piglin_brute','minecraft:hoglin','minecraft:zoglin','minecraft:drowned','minecraft:creeper','minecraft:warden','minecraft:elder_guardian','mutantmonsters:mutant_skeleton','mutantmonsters:mutant_zombie']
  function skillFor(m,r,t){var i=id(m),dist=m.distanceToSqr(t),n=r.profile;if(!n)return null
    if(i==='minecraft:creeper'){if(n==='charge_power'&&C.chargeCreeper&&!m.isPowered()&&!m.isIgnited()&&dist<=144)return n;if(n==='shock'&&dist<=36)return 'repel';if(n==='chain_signal'&&dist<=144)return 'rally';return null}
    if(n==='medic'||n==='support'||n==='ward'||n==='mount'||n==='native_anchor')return null
    if(n==='fang_zone')return C.zones&&dist<=100?n:null
    if(n==='breach'||n==='decoy'){if(air.indexOf(i)>=0||i==='minecraft:enderman')return null;return Safety.permits(n,dist)?n:null}
    if(n.indexOf('water_')===0)return C.waterNavigation&&m.isInWater()&&t.isInWater()&&dist<=256?n:null
    if(n==='rally')return dist<=256?n:null
    if(n==='shield')return dist<=100&&isShield(m)?n:null
    if(n==='protect')return dist<=100?'repel':null
    if(n==='pull')return dist<=16?n:null
    if(n==='mark')return dist<=256?n:null
    if(n==='weakness'||n==='repel')return dist<=64?n:null
    if(n.indexOf('_zone')>=0)return C.zones&&dist<=100?n:null
    if(i==='minecraft:enderman'||air.indexOf(i)>=0){if(!C.experimentalMobility)return null;if(n==='teleport_flank')return dist>9&&dist<=144?n:null;if(n.indexOf('water_')===0||n.indexOf('air_')===0)return dist<=256?n:null;return null}
    if(n==='dust_advance')return dist>9&&dist<=100?n:null
    if(n==='advance')return dist>9&&dist<=100?n:null
    if(n==='flank')return dist>16&&dist<=196?n:null
    if(n==='retreat')return dist<=64?n:null
    if(n==='cover')return dist>25&&dist<=256?n:null
    return null
  }
  function support(m,r){if(!ready(m,'support_next'))return;var ward=r.profile==='ward',fx=ward?Effects.ABSORPTION:Effects.FIRE_RESISTANCE;var ally=bestAlly(m,8,x=>!!target(x)&&!bossImmune(x)&&!x.hasEffect(fx));if(!ally)return;if(ally.addEffect(new Effect(fx,ward?60:100,0,false,true,true))){cd(m,'support_next',300);tell(m,Particles.ENCHANT)}}
  function addZone(m,t,n,kind){if(!C.zones||zones.length>=C.maxZones)return;zones.push({m:m,t:t,n:n,kind:kind||'role',x:t.getX(),y:t.getY(),z:t.getZ(),end:tick+80});tell(t,Particles.POOF)}
  function zoneTick(){if(tick%10!==0)return;zones=zones.filter(z=>{if(!C.zones||!Safety.enabled(z.kind,C)||tick>=z.end||!valid(z.m)||!z.t.isAlive()||!same(z.m,z.t))return false;try{var l=levelOf(z.m);l.sendParticles(Particles.POOF,z.x,z.y+.2,z.z,10,1.5,.2,1.5,.01);var pool=[z.t];neighbors(z.m,14,x=>{var v=target(x);if(allied(z.m,x)&&v&&!pool.some(p=>key(p)===key(v)))pool.push(v)});var count=0;pool.forEach(t=>{if(count>=C.maxZoneTargets||!opponent(z.m,t,true)||bossImmune(t)||!ready(t,'control_until'))return;var dx=t.getX()-z.x,dy=t.getY()-z.y,dz=t.getZ()-z.z;if(dx*dx+dy*dy+dz*dz>9)return;var mode=Safety.zone(z.n),fx=mode==='poison'?Effects.POISON:mode==='weakness'?Effects.WEAKNESS:mode==='blindness'?Effects.BLINDNESS:Effects.MOVEMENT_SLOWDOWN;var ok=false;if(mode==='fire'){if(!t.fireImmune()&&!t.isOnFire()){t.setRemainingFireTicks(30);ok=true}}else ok=t.addEffect(new Effect(fx,30,0,false,true,true));if(ok){cd(t,'control_until',100);count++}});return true}catch(e){warn('zone',e);return false}})}
  function powerCreeper(m){if(m.isPowered()||m.isIgnited()||m.getSwellDir()>0)return false;var n=new Nbt();m.addAdditionalSaveData(n);n.putBoolean('powered',true);m.readAdditionalSaveData(n);return m.isPowered()}
  function specialMove(m,t,n){var water=n.indexOf('water_')===0;if(water?(!C.waterNavigation||!m.isInWater()||!t.isInWater()):!C.experimentalMobility)return false;var v=Safety.vector(n,t.getX()-m.getX(),t.getY()-m.getY(),t.getZ()-m.getZ(),Safety.side(key(m)));if(!v)return false;var x=m.getX()+v.x,y=m.getY()+v.y,z=m.getZ()+v.z,l=levelOf(m),p=Pos.containing(x,y,z);if(!l.hasChunkAt(p)||!l.getWorldBorder().isWithinBounds(p)||water&&!l.getBlockState(p).getFluidState().is(FluidTags.WATER)||!water&&!l.getBlockState(p).isAir())return false;if(water)return m.getNavigation().moveTo(x,y,z,1.0);m.getMoveControl().setWantedPosition(x,y,z,1.0);return true}
  function begin(m,t,name,wait,delay,kind){kind=kind||'role';if(!Safety.enabled(kind,C)||!Safety.permits(name,m.distanceToSqr(t))||active.size>=64||active.has(key(m))||!ready(m,'alpha2_skill')||!current(m,t,true))return false;cd(m,'alpha2_skill',delay);active.set(key(m),{m:m,t:t,name:name,kind:kind,due:tick+wait,expires:tick+wait+10});tell(m,Particles.ENCHANT);return true}
  function executeSkill(a){var m=a.m,t=a.t,n=a.name;if(!current(m,t,true)||!Safety.enabled(a.kind||'role',C)||!Safety.permits(n,m.distanceToSqr(t)))return;var dist=m.distanceToSqr(t);tell(m,Particles.POOF)
    if(n==='charge_power'){if(C.chargeCreeper)powerCreeper(m);return}
    if(n==='bone_shield'){if(C.boneShield&&id(m)==='mutantmonsters:mutant_skeleton'){pd(m).putInt(P+'bone_charges',3);cd(m,'bone_until',160);tell(m,Particles.ENCHANT)}return}
    if(n==='breach'){step(m,t,3,false,0);return}
    if(n==='decoy'){tell(m,Particles.POOF);step(m,t,2,true,2);return}
    if(n==='teleport_flank'&&C.experimentalMobility){var x=t.getX()-3,z=t.getZ()+((seq++%2===0)?3:-3),y=t.getY();if(levelOf(m).hasChunkAt(Pos.containing(x,y,z)))m.randomTeleport(x,y,z,true);return}
    if(n.indexOf('_zone')>=0){addZone(m,t,n,a.kind);return}
    if(n==='mark'){pd(t).putLong(P+'marked_until',clock(t)+100);pd(t).putString(P+'marked_faction',faction(m));neighbors(m,12,x=>{if(allied(m,x)&&target(x)&&key(target(x))===key(t))pd(x).putLong(P+'rally_until',clock(x)+100)});return}
    if(n==='dust_advance'){step(m,t,3,false,0);tell(m,Particles.POOF);return}
    if(n.indexOf('water_')===0||n.indexOf('air_')===0){specialMove(m,t,n);return}
    if(n==='slow'||n==='weakness'){debuff(m,t,n==='slow'?Effects.MOVEMENT_SLOWDOWN:Effects.WEAKNESS,40);return}
    if(n==='pull'){if(dist<=25&&debuff(m,t,Effects.MOVEMENT_SLOWDOWN,40)){var dx=t.getX()-m.getX(),dz=t.getZ()-m.getZ();if(dx*dx+dz*dz>.01&&!t.isPassenger())t.knockback(.35,dx,dz)}return}
    if(n==='shield'){shield(m,t);return}
    if(n==='advance'){if(dist>4)step(m,t,3,false,0);return}
    if(n==='flank'){step(m,t,2,false,(Math.random()<.5?-1:1)*3);return}
    if(n==='retreat'){step(m,t,3,true,0);return}
    if(n==='cover'){var ally=bestAlly(m,12,x=>{var r=role(x),v=target(x);return r&&r.tactic==='assault'&&v&&key(v)===key(t)});if(ally)step(m,t,0,false,(Math.random()<.5?-1:1)*2);return}
    if(n==='rally'){neighbors(m,16,x=>{var v=target(x);if(allied(m,x)&&v&&key(v)===key(t))pd(x).putLong(P+'rally_until',clock(x)+80)});return}
    if(n==='repel'&&dist<=64&&debuff(m,t,Effects.MOVEMENT_SLOWDOWN,30)){var dx=m.getX()-t.getX(),dz=m.getZ()-t.getZ();if(dx*dx+dz*dz>.01&&!t.isPassenger())t.knockback(.45,dx,dz)}
  }
  function skillTick(){guardTick();if(!C.skills&&!C.bossSkills){active.clear();return}active.forEach((a,k)=>{try{if(!Safety.enabled(a.kind||'role',C)||!valid(a.m)||!current(a.m,a.t,true)||tick>a.expires){active.delete(k);return}if(tick>=a.due){active.delete(k);executeSkill(a)}}catch(e){active.delete(k);warn('skill '+a.name,e)}})}
  function suggestSkill(m,r){if(!C.skills||!ready(m,'alpha2_skill')||active.has(key(m)))return;var t=target(m);if(!t||!current(m,t,true))return;var n=skillFor(m,r,t);if(n)begin(m,t,n,20,200)}
  // Boss abilities are additive utility, never cancel or replace native animations/attack state.
  function bossSkill(m,phase){if(!C.bossSkills||phase<2||!ready(m,'alpha2_skill'))return;var t=target(m);if(!t||!current(m,t,true))return;var i=id(m),dist=m.distanceToSqr(t),n=null
    var choices=Tactical.bossOptions(i,phase,dist,C.zones,C.elderRally);if(i==='mutantmonsters:mutant_skeleton'&&phase>=3&&C.boneShield&&dist<=256)choices.push('bone_shield');n=Tactical.nextSkill(choices,pd(m).getString(P+'boss_last_skill'))
    if(n&&begin(m,t,n,30,300,'boss'))pd(m).putString(P+'boss_last_skill',n)
  }
  // Interrupt our pending skills on successful incoming damage; do not cancel original event.
  try{var DamagePost=Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingDamageEvent$Post');NativeEvents.onEvent(DamagePost,e=>{try{var m=e.getEntity();if(active.has(key(m))&&e.getNewDamage()>0)active.delete(key(m))}catch(err){warn('interrupt',err)}})}catch(err){warn('interrupt hook',err)}

  var bannerColors={'minecraft:zombie':'red','minecraft:husk':'orange','minecraft:drowned':'cyan','minecraft:zombie_villager':'red','minecraft:skeleton':'white','minecraft:stray':'light_blue','minecraft:bogged':'green','minecraft:spider':'purple','minecraft:cave_spider':'purple','minecraft:pillager':'gray','minecraft:piglin':'yellow','minecraft:piglin_brute':'yellow','minecraft:wither_skeleton':'black','minecraft:blaze':'orange','minecraft:hoglin':'red','minecraft:zoglin':'brown','minecraft:zombified_piglin':'brown','minecraft:guardian':'cyan','minecraft:shulker':'magenta','minecraft:breeze':'light_gray'}
  function flagPose(m){var yaw=m.getYRot(),a=yaw*Math.PI/180,back=Math.min(.24,m.getBbWidth()*.33);return [m.getX()+Math.sin(a)*back,m.getY()+m.getBbHeight()+.08,m.getZ()-Math.cos(a)*back,yaw]}
  function bannerTick(){var clean=staleDisplays.splice(0,64);clean.forEach(x=>{if(!x.isRemoved())x.discard()});banners.forEach((f,k)=>{var m=M.get(k);if(!C.bannerDisplay||!valid(m)||f.isRemoved()||!same(m,f)){banners.delete(k);if(!f.isRemoved())f.discard();return}try{var q=flagPose(m);f.moveTo(q[0],q[1],q[2],q[3],0)}catch(e){warn('banner follow',e);banners.delete(k);f.discard()}});if(!C.bannerDisplay||tick%20!==0)return;M.forEach((m,k)=>{if(banners.size>=C.maxBanners||banners.has(k)||!valid(m)||!m.getTags().contains('tln_ci_captain'))return;try{var l=levelOf(m),q=flagPose(m),f=Reg.ENTITY_TYPE.get(RL.parse('minecraft:item_display')).create(l);if(!f)return;var species=id(m),color=bannerColors[species]||'gray',light=['white','yellow','light_gray','light_blue','orange'].indexOf(color)>=0,crest='triangle_bottom';if(['minecraft:drowned','minecraft:guardian'].indexOf(species)>=0)crest='stripe_downleft';else if(['minecraft:skeleton','minecraft:stray','minecraft:bogged','minecraft:wither_skeleton'].indexOf(species)>=0)crest='rhombus';else if(['minecraft:piglin','minecraft:piglin_brute','minecraft:zombified_piglin'].indexOf(species)>=0)crest='half_vertical';var layers=[{pattern:'minecraft:border',color:light?'gray':'black'},{pattern:'minecraft:stripe_center',color:light?'orange':'light_gray'},{pattern:'minecraft:'+crest,color:light?'brown':'white'}];f.load(TagParser.parseTag('{item:{id:"minecraft:'+color+'_banner",count:1,components:{"minecraft:banner_patterns":'+JSON.stringify(layers)+'}},item_display:"fixed",billboard:"fixed",teleport_duration:5,view_range:0.75f,transformation:{translation:[0.0f,0.0f,0.0f],scale:[0.8f,0.8f,0.8f],left_rotation:[0.0f,0.0f,0.0f,1.0f],right_rotation:[0.0f,0.0f,0.0f,1.0f]}}'));f.moveTo(q[0],q[1],q[2],q[3],0);f.addTag('tln_ci_banner_display');pd(f).putString(P+'banner_owner',k);var fk=key(f);creatingFlags.add(fk);try{if(l.addFreshEntity(f))banners.set(k,f)}finally{creatingFlags.delete(fk)}}catch(err){warn('banner',err)}})}
  function rebuildRoster(){roster=new Map();M.forEach(m=>{if(!valid(m))return;var k=pd(m).getString(P+'leader');if(k&&k!==key(m)){var a=roster.get(k)||[];a.push(pd(m).getString(P+'role'));roster.set(k,a)}})}
  function leaderOf(m,d){var p=pd(m),k=p.getString(P+'leader');if(k===key(m))return null;if(k&&knownDead(m,k)){p.putString(P+'leader','');k=''}var leader=M.get(k);if(k)return valid(leader)&&same(m,leader)&&allied(m,leader)?leader:null;if(!d.leader||m.getTags().contains('tln_ci_captain'))return null;leader=bestAlly(m,24,x=>id(x)===id(m)&&x.getTags().contains('tln_ci_captain')&&Policy.vacant(readSlots(m),key(x),p.getString(P+'role'))&&(roster.get(key(x))||[]).indexOf(p.getString(P+'role'))<0);if(leader){k=key(leader);if(!reserveSlot(m,k,p.getString(P+'role'),d))return null;p.putString(P+'leader',k);var members=roster.get(k)||[];members.push(p.getString(P+'role'));roster.set(k,members)}return leader}
  function formation(m,r,d,leader){if(!C.formation||!leader||!ready(m,'formation_next')||m.isPassenger()||m.isVehicle()||m.isLeashed&&m.isLeashed())return false;var i=id(m);if(['minecraft:shulker','minecraft:breeze','minecraft:creeper','minecraft:ghast','minecraft:blaze','minecraft:vex'].indexOf(i)>=0||d.water&&(!C.waterNavigation||!m.isInWater()||!leader.isInWater()))return false;var yaw=leader.getYRot()*Math.PI/180,fx=-Math.sin(yaw),fz=Math.cos(yaw),slot=d.roles.findIndex(x=>x.id===r.id)-1,front=r.tactic==='assault'||r.tactic==='breach',back=r.tactic==='sniper'||r.tactic==='suppress'||r.tactic==='ranged_control',f=front?3:back?-3:r.tactic==='guard'?-.5:0,side=(slot%2===0?1:-1)*(r.tactic==='guard'?1.6:3),x=leader.getX()+fx*f+fz*side,y=leader.getY(),z=leader.getZ()+fz*f-fx*side;if(d.water)y+=(slot%3-1)*1.5;var l=levelOf(m),pos=Pos.containing(x,y,z);if(!l.hasChunkAt(pos))return false;if(d.water&&!l.getBlockState(pos).getFluidState().is(FluidTags.WATER))return false;var dist=m.distanceToSqr(leader);if(dist>1024||dist<4)return false;cd(m,'formation_next',40);return m.getNavigation().moveTo(x,y,z,1.0)}
  function combatTactics(m,r,t,leader){if(!t||!current(m,t,true)||!ready(m,'tactical_move')||m.isPassenger()||m.isVehicle())return;
    var ally=bestAlly(m,12,x=>{var v=target(x),rr=role(x);return v&&rr&&key(v)===key(t)&&Policy.compatible(r.tactic,rr.tactic)});
    var plan=Tactical.movement({uuid:key(m),tactic:r.tactic,distance:m.distanceToSqr(t),partner:!!ally,rallied:!ready(m,'rally_until'),marked:!ready(t,'marked_until')&&pd(t).getString(P+'marked_faction')===faction(m),leaderDistance:leader?m.distanceToSqr(leader):0});
    if(!plan)return;cd(m,'tactical_move',40);if(plan.kind==='guard'&&leader)m.getNavigation().moveTo(leader,1.0);else if(plan.kind==='step')step(m,t,plan.distance,plan.away,plan.side)
  }
  function tryMount(m,r){if(r.profile!=='mount'||!ready(m,'mount_next')||m.isVehicle()||m.isPassenger()||!target(m))return;var t=target(m),a=bestAlly(m,5,x=>{var k=id(x),rr=role(x),v=target(x);return rr&&v&&key(v)===key(t)&&['minecraft:skeleton','minecraft:stray','minecraft:bogged','minecraft:zombie','minecraft:husk'].indexOf(k)>=0&&!x.isPassenger()&&!x.isVehicle()&&!x.isLeashed()});if(!a)return;cd(m,'mount_next',400);a.startRiding(m,false)}
    function shareTarget(m,d,leader){if(!C.shareTargets||!leader||d.neutral||target(m)||m.isPassenger()||['minecraft:piglin','minecraft:piglin_brute','minecraft:hoglin','minecraft:zoglin','minecraft:enderman','minecraft:vex','minecraft:shulker','minecraft:breeze'].indexOf(id(m))>=0)return null;var t=target(leader);if(!t||m.distanceToSqr(t)>256||!opponent(m,t,true))return null;if(d.water&&!t.isInWater())return null;m.setTarget(t);return target(m)}
  // Loaded escort assignment only; never spawns entities or changes equipment.
  // Existing permanent guard roles retain their squad membership.
  function commanderEscort(m,r,d,leader){
    if(!C.formation||!leader||r.tactic!=='guard'||d.neutral||d.water||air.indexOf(id(m))>=0||m.isPassenger()||m.isVehicle()||(m.isLeashed&&m.isLeashed()))return false;
    if(!leader.getTags().contains('tln_ci_captain'))return false;
    var lk=key(leader),guards=[];
    neighbors(leader,24,x=>{var rr=role(x);if(valid(x)&&id(x)===id(leader)&&rr&&rr.tactic==='guard'&&pd(x).getString(P+'leader')===lk&&Math.abs(x.getY()-leader.getY())<=8)guards.push(key(x))});
    guards.sort();var slot=guards.indexOf(key(m));if(slot<0||slot>=2)return false;
    var t=target(m);
    if(t&&t.distanceToSqr(leader)>36){m.setTarget(null);active.delete(key(m));}
    if(t&&t.distanceToSqr(leader)<=36&&m.distanceToSqr(leader)<=16)return false;
    if(!ready(m,'escort_move'))return true;
    var a=leader.getYRot()*Math.PI/180,side=slot===0?-2.5:2.5;
    var x=leader.getX()+Math.cos(a)*side,y=leader.getY(),z=leader.getZ()+Math.sin(a)*side;
    var l=levelOf(m);if(!l.hasChunkAt(Pos.containing(x,y,z)))return false;
    cd(m,'escort_move',10);
    m.getNavigation().moveTo(x,y,z,1.1);
    return true;
  }
  function tactic(m){if(!valid(m)||!pd(m).getBoolean(P+'initialized'))return;var p=pd(m),r=role(m),d=C.roles[id(m)];if(!d)return;equipmentAudit(m);if(!r||!C.tactics)return;var t=target(m),leader=leaderOf(m,d);if(commanderEscort(m,r,d,leader))return;if(r.tactic==='medic')medic(m);if(C.support&&(r.tactic==='support'||r.profile==='ward'))support(m,r);if(C.experimentalMobility)tryMount(m,r);suggestSkill(m,r);if(active.has(key(m))||guarding.has(key(m)))return;
    if(!t){t=shareTarget(m,d,leader);if(!t){if(leader)formation(m,r,d,leader);return}}
    // Native brain controllers and special movement retain control, unless optional adapter is explicitly enabled.
    if(d.neutral||air.indexOf(id(m))>=0||id(m)==='minecraft:enderman')return
    combatTactics(m,r,t,leader)
  }
  try {
    var Arrow=Java.loadClass('net.minecraft.world.entity.projectile.AbstractArrow')
    var ConfirmedDamage=Java.loadClass('net.neoforged.neoforge.event.entity.living.LivingDamageEvent$Post')
    NativeEvents.onEvent(ConfirmedDamage,e=>{try{if(!C.tactics||e.getNewDamage()<=0)return;var a=e.getSource().getDirectEntity();if(!(a instanceof Arrow)||levelOf(a).isClientSide())return;var m=a.getOwner(),t=e.getEntity();if(!(m instanceof Mob)||!valid(m)||!pd(m).getBoolean(P+'initialized'))return;var r=role(m);if(r&&r.tactic==='ranged_control'&&current(m,t,true)){if(C.skills&&id(m)==='minecraft:skeleton'){if(ready(m,'skill_next')&&debuff(m,t,Effects.WEAKNESS,40))cd(m,'skill_next',240)}else control(m,t)}}catch(err){warn('confirmed arrow',err)}})
  }catch(err){warn('confirmed arrow registration',err)}
  function snowProtector(victim,owner){if(!C.snowArrowProtection||!C.mutantSnowSupport||!Safety.friendly(id(victim)))return null;var best=null,bd=36;snow.forEach(m=>{if(!valid(m)||!same(m,victim)||!ready(m,'snow_intercept')||!current(m,owner,true)||!m.hasLineOfSight(victim))return;var d=m.distanceToSqr(victim);if(d<=bd){best=m;bd=d}});return best}
  function projectileImpact(e){if(e.isCanceled())return;var a=e.getProjectile(),hit=e.getRayTraceResult();if(levelOf(a).isClientSide()||a.isRemoved()||!(hit instanceof EntityHit))return;var victim=hit.getEntity(),owner=a.getOwner();if(!(victim instanceof Living)||!(owner instanceof Living)||!valid(victim)||!valid(owner)||!same(owner,victim))return;
    var boss=id(victim)==='mutantmonsters:mutant_skeleton',charges=boss?Safety.shieldCharges(pd(victim).getInt(P+'bone_charges'),pd(victim).getLong(P+'bone_until'),clock(victim)):0;
    if(C.bossSkills&&C.boneShield&&charges>0&&id(a)==='minecraft:snowball'&&id(owner)==='mutantmonsters:mutant_snow_golem'&&current(owner,victim,true)){pd(victim).putInt(P+'bone_charges',0);tell(victim,Particles.POOF);return}
    if(!Safety.arrow(id(a)))return;
    if(C.bossSkills&&C.boneShield&&charges>0&&current(victim,owner,true)){e.setCanceled(true);a.discard();pd(victim).putInt(P+'bone_charges',charges-1);tell(victim,Particles.POOF);return}
    if(!(owner instanceof Mob)||!current(owner,victim,true))return;var protector=snowProtector(victim,owner);if(!protector)return;e.setCanceled(true);a.discard();cd(protector,'snow_intercept',80);tell(protector,Particles.SNOWFLAKE)
  }
  var EntityHit=null;try{EntityHit=Java.loadClass('net.minecraft.world.phys.EntityHitResult');var Impact=Java.loadClass('net.neoforged.neoforge.event.entity.ProjectileImpactEvent');NativeEvents.onEvent(Impact,e=>{try{projectileImpact(e)}catch(err){warn('projectile protection',err)}})}catch(err){warn('projectile impact registration',err)}
  try{var Detonate=Java.loadClass('net.neoforged.neoforge.event.level.ExplosionEvent$Detonate');NativeEvents.onEvent(Detonate,e=>{try{if(!C.shockTerrainProtection||e.getLevel().isClientSide())return;var m=e.getExplosion().getDirectSourceEntity();if(!(m instanceof Mob)||id(m)!=='minecraft:creeper')return;var r=role(m);if(r&&r.id==='shock')e.getAffectedBlocks().clear()}catch(err){warn('shock terrain',err)}})}catch(e){warn('explosion hook',e)}
  // Stage cap audit only on newly tracked mobs (including ordinary). Never recreate lost items or add drops.
  function cappedItem(raw,stageAtSpawn){if(raw==='minecraft:trident'&&stageAtSpawn===0)return 'iron_sword';var match=/^minecraft:(netherite|diamond|golden)_(sword|axe|pickaxe|shovel|hoe|helmet|chestplate|leggings|boots)$/.exec(raw);if(!match)return null;var limit=match[1]==='netherite'?2:1;if(limit<=stageAtSpawn)return null;return (stageAtSpawn===0?'iron':'diamond')+'_'+match[2]}
  function equipmentAudit(m){if(!C.equipment||!C.equipmentAudit)return;var r=role(m);if((!r&&!pd(m).getBoolean(P+'ordinary'))||!ready(m,'equip_audit'))return;cd(m,'equip_audit',200);var p=pd(m),stageAtSpawn=Math.max(0,Math.min(2,p.getInt(P+'stage')));var all=[Slots.MAINHAND,Slots.OFFHAND].concat(arm);
    for(var i=0;i<all.length;i++){var st=m.getItemBySlot(all[i]);if(st.isEmpty())continue;var raw=String(Reg.ITEM.getKey(st.getItem())),next=cappedItem(raw,stageAtSpawn);if(!next)continue;var replacement=item(next);if(st.isDamageableItem()&&replacement.isDamageableItem()){var ratio=st.getDamageValue()/Math.max(1,st.getMaxDamage());replacement.setDamageValue(Math.min(replacement.getMaxDamage()-1,Math.floor(ratio*replacement.getMaxDamage())))}m.setItemSlot(all[i],replacement);m.setDropChance(all[i],0.0);console.info('[TLN-CI alpha6] stage cap corrected '+raw+' -> '+next)}
  }
  // Do not reparent when a bound captain is merely unloaded. Record actual death on loaded members.
  // EntityLeaveLevelEvent distinguishes killed removal from chunk unload in the core leave handler.
  // Presentation-only bridge: reuse the actual Boss AI Tweaks bar, never change entity custom name.
  var NativeBossBridge=null,elderBarWarned=false
  try{NativeBossBridge=Java.loadClass('dev.tln.ci.NativeBosses')}catch(ignore){}
  function existingElderBar(m){
    if(NativeBossBridge)try{var bar=NativeBossBridge.existingElderBar(m);if(bar)return bar}catch(ignore){}
    try{
      var cls=m.getClass()
      while(cls){var fields=cls.getDeclaredFields();for(var i=0;i<fields.length;i++){
        var f=fields[i];if(String(f.getName()).endsWith('boss_ai_tweaks$bossBar')&&String(f.getType().getName())==='net.minecraft.server.level.ServerBossEvent'){
          if(f.trySetAccessible())return f.get(m)
        }
      }cls=cls.getSuperclass()}
    }catch(ignore){}
    return null
  }
  function boss(b,server,skillsDue){
    var m=b.m
    if(!m||m.isRemoved()||!m.isAddedToLevel()){if(b.bar)b.bar.removeAllPlayers();B.delete(key(m));return}
    if(!m.isAlive()){if(b.bar)b.bar.removeAllPlayers();return} // preserve registration during mutant revival
    var hp=Math.max(0,Math.min(1,m.getHealth()/Math.max(1,m.getMaxHealth()))),p=pd(m),phase=Tactical.bossPhase(hp,Math.max(p.getInt(P+'phase'),p.getInt('tln_ci_native_boss_phase')))
    p.putInt(P+'phase',phase)
    if(skillsDue)bossSkill(m,phase)
    var elder=id(m)==='minecraft:elder_guardian',title=Text.literal(Tactical.bossTitle(id(m),phase))
    if(!b.bar){
      if(elder)b.bar=existingElderBar(m)
      if(!b.bar&&elder&&Platform.isLoaded('boss_ai_tweaks')){
        if(!elderBarWarned){elderBarWarned=true;warn('elder bar','existing Boss AI Tweaks bar unavailable; no duplicate created')}
        return
      }
      if(!b.bar)b.bar=new BossBar(title,Color.PINK,Overlay.PROGRESS)
    }
    b.bar.setName(title);b.bar.setProgress(hp);b.bar.setColor(Color.PINK);b.bar.setOverlay(Overlay.PROGRESS);b.bar.setVisible(true)
    var it=server.getPlayerList().getPlayers().iterator()
    while(it.hasNext()){var player=it.next();if(player.isAlive()&&!player.isSpectator()&&same(m,player)&&m.distanceToSqr(player)<=4096)b.bar.addPlayer(player);else b.bar.removePlayer(player)}
  }
  function snowTick(){if(!C.mutantSnowSupport)return;snow.forEach(m=>{try{if(!valid(m)||!ready(m,'snow_support'))return;var t=target(m);if(!t||!current(m,t,true)||m.distanceToSqr(t)>100||String(t.getEntityType().getCategory())!=='MONSTER'&&String(t.getEntityType().getCategory()).toUpperCase()!=='MONSTER')return;if(bossImmune(t)){tell(m,Particles.SNOWFLAKE);cd(m,'snow_support',200);return}if(debuff(m,t,Effects.MOVEMENT_SLOWDOWN,40)){tell(m,Particles.SNOWFLAKE);cd(m,'snow_support',200)}}catch(e){warn('mutant snow',e)}})}
  function updateStage(server){var data=server.persistentData;stage=Math.max(0,Math.min(2,data.getInt(P+'world_stage')));var it=server.getPlayerList().getPlayers().iterator();while(it.hasNext()){var p=it.next(),d=dim(levelOf(p));if(d==='minecraft:the_end')stage=2;else if(d==='minecraft:the_nether')stage=Math.max(1,stage)}data.putInt(P+'world_stage',stage)}
  var cursor=0
  ServerEvents.tick(e=>{tick++;if(tick%10===0){rebuildGrid();rebuildRoster();zoneTick();snowTick()}if(tick%5===0)bannerTick();skillTick();if(tick%20===1){try{updateStage(e.server)}catch(err){warn('stage',err)}}
    var budget=C.squadSpawnPerTick,rest=[];for(var i=0;i<queue.length;i++){var q=queue[i];if(q.due>tick||budget<=0){rest.push(q);continue}pendingKeys.delete(q.k);try{init(q.m)}catch(err){try{pd(q.m).putBoolean(P+'failed',true)}catch(ignore){}warn('init',err)}finally{budget--}}queue=rest
    if(tick%10===0){var keys=Array.from(M.keys());for(var j=0;j<Math.min(C.maxManagedPerTick,keys.length);j++){var k=keys[(cursor+j)%keys.length],m=M.get(k);try{if(!valid(m))M.delete(k);else if(!pd(m).getBoolean(P+'initialized')&&!pd(m).getBoolean(P+'failed'))enqueue(m);else tactic(m)}catch(err){warn('tactics',err)}}cursor=keys.length?(cursor+C.maxManagedPerTick)%keys.length:0}
    if(C.bossMonitor)B.forEach(b=>{try{var due=tick%20===0;if(due||id(b.m)==='minecraft:elder_guardian')boss(b,e.server,due)}catch(err){warn('boss',err)}})
  })
  console.info('[TLN-CI alpha6] loaded bounded skills, water navigation and arrow protection; runtime validation required')
})()
