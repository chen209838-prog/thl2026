from pathlib import Path
p=Path('kubejs/server_scripts/46_tln_combat_intelligence.js')
s=p.read_text()
def replace(a,b):
 global s
 assert a in s,a[:120]
 s=s.replace(a,b,1)
replace('alpha.3. Experimental','alpha.4. Experimental')
replace('  var C=global.tlnCombatConfig','  var C=global.tlnCombatConfig, Policy=global.tlnCombatPolicy')
replace("  if(!C)return", "  if(!C)return\n  if(!Policy){console.error('[TLN-CI alpha4] missing startup policy; restart with both startup scripts');return}")
replace("  function worldData(m){return levelOf(m).getServer().persistentData}",'''  function worldData(m){return levelOf(m).getServer().persistentData}
  // A persistent manifest reserves each role even when its member is in an unloaded chunk.
  // Legacy captains without a manifest retain followers but cannot recruit unknown vacant slots.
  function allowedSlots(d){return d.roles.filter(r=>r.id!==d.leader).map(r=>r.id)}
  function readSlots(m){return worldData(m).getCompound(P+'squad_slots_v4')}
  function saveSlots(m,data){worldData(m).put(P+'squad_slots_v4',data)}
  function openSlots(m){var data=readSlots(m),ok=Policy.open(data,key(m),2048,new Nbt());if(ok)saveSlots(m,data);return ok}
  function reserveSlot(m,leader,r,d){var data=readSlots(m),ok=Policy.claim(data,leader,r,key(m),allowedSlots(d));if(ok)saveSlots(m,data);return ok}
  function freeSlot(m){var p=pd(m),leader=p.getString(P+'leader');if(!leader||leader===key(m))return;var data=readSlots(m);if(Policy.release(data,leader,p.getString(P+'role'),key(m)))saveSlots(m,data)}
  function closeSlots(m){var data=readSlots(m);Policy.close(data,key(m));saveSlots(m,data)}''')
replace("function retire(m){var k=key(m);try{deadRecord(m,k)}", "function retire(m){var k=key(m);try{deadRecord(m,k);closeSlots(m)}")
replace("if(m instanceof Mob&&m.getTags().contains('tln_ci_captain')){var why=String(m.getRemovalReason());if(why==='KILLED'||why==='DISCARDED')retire(m)}", "if(m instanceof Mob){var why=String(m.getRemovalReason());if(why==='KILLED'||why==='DISCARDED'){if(m.getTags().contains('tln_ci_captain'))retire(m);else if(pd(m).contains(P+'role'))freeSlot(m)}}")
start=s.index('  NativeEvents.onEvent(conversion,');end=s.index('\n  function qroll',start)
s=s[:start]+'''  NativeEvents.onEvent(conversion,e=>{try{
    if(!C.conversion)return;var a=e.getEntity(),b=e.getOutcome();if(!(a instanceof Mob)||!(b instanceof Mob)||levelOf(a).isClientSide())return;
    var p=pd(a),old=role(a),d=C.roles[id(b)];if(!d||(!old&&!p.getBoolean(P+'ordinary')))return;
    var q=pd(b),r=old?Policy.conversion(id(a),id(b),old.id,d):null,previous=q.getString(P+'role');
    if(previous)b.removeTag('tln_ci_role_'+previous);b.removeTag('tln_ci_managed');b.removeTag('tln_ci_captain');q.remove(P+'role');q.remove(P+'tactic');q.remove(P+'ordinary');q.remove(P+'leader');q.remove(P+'squad_live');
    if(!r||(r.id===d.leader&&b.isBaby())){q.putBoolean(P+'ordinary',true);q.putInt(P+'stage',p.getInt(P+'stage'));q.putInt(P+'tier',p.getInt(P+'tier'));q.putBoolean(P+'extra',p.getBoolean(P+'extra'));if(old)freeSlot(a)}
    else{record(b,r,p.getInt(P+'tier'),p.getInt(P+'stage'),'',p.getBoolean(P+'extra'));
      if(r.id===d.leader){b.addTag('tln_ci_captain');q.putString(P+'leader',key(b));openSlots(b);if(a.getTags().contains('tln_ci_captain'))retire(a)}
      else if(id(a)===id(b)){var leader=p.getString(P+'leader'),data=readSlots(a);if(Policy.transfer(data,leader,r.id,key(a),key(b),allowedSlots(d))){saveSlots(a,data);q.putString(P+'leader',leader)}else freeSlot(a)}
      else freeSlot(a)
    }
    q.putBoolean(P+'eligible',false);q.putBoolean(P+'assembled',true);q.putBoolean(P+'initialized',true);index(b)
  }catch(err){warn('conversion',err)}})}catch(err){warn('conversion hook',err)}''' + s[end:]
replace("    p.putBoolean(P+'assembled',true) // once only, including a failed safety check", "    p.putBoolean(P+'assembled',true) // once only, including a failed safety check\n    if(!openSlots(m)){warn('squad manifest budget',key(m));return}")
replace("record(x,roles[i],p.getInt(P+'tier'),p.getInt(P+'stage'),key(m),true);Hook", "record(x,roles[i],p.getInt(P+'tier'),p.getInt(P+'stage'),key(m),true);if(!reserveSlot(x,key(m),roles[i].id,d))throw Error('slot reservation failed');Hook")
replace("made.forEach(x=>{try{x.discard()}", "made.forEach(x=>{try{freeSlot(x);x.discard()}")
replace("p.putString(P+'leader',key(m));squad(m,r,d)", "p.putString(P+'leader',key(m));openSlots(m);squad(m,r,d)")
replace("(roster.get(key(x))||[]).length<4&&(roster.get(key(x))||[]).indexOf(p.getString(P+'role'))<0", "Policy.vacant(readSlots(m),key(x),p.getString(P+'role'))&&(roster.get(key(x))||[]).indexOf(p.getString(P+'role'))<0")
replace("if(leader){k=key(leader);p.putString(P+'leader',k);", "if(leader){k=key(leader);if(!reserveSlot(m,k,p.getString(P+'role'),d))return null;p.putString(P+'leader',k);")
replace("((r.tactic==='assault'&&rr.tactic==='suppress')||(r.tactic==='flank'&&rr.tactic==='control')||(r.tactic==='suppress'&&rr.tactic==='assault')||(r.tactic==='guard'&&rr.tactic==='medic'))", "Policy.compatible(r.tactic,rr.tactic)")
# safety: support ward currently unreachable because profile check r.tactic support only, fine. Fix stale guard on config toggle & disabled elder behavior preserved.
# Captain conversion when original is captain but target ordinary: retire now, no orphaned persistent manifest.
replace("if(old)freeSlot(a)}", "if(old){if(a.getTags().contains('tln_ci_captain'))retire(a);else freeSlot(a)}}")
# Always cap new ordinary conversion even if inherited equipment had a recent audit on outcome.
replace("q.putBoolean(P+'eligible',false);q.putBoolean(P+'assembled',true);q.putBoolean(P+'initialized',true);index(b)","q.remove(P+'equip_audit');q.putBoolean(P+'eligible',false);q.putBoolean(P+'assembled',true);q.putBoolean(P+'initialized',true);index(b)")
s=s.replace('[TLN-CI alpha3]','[TLN-CI alpha4]').replace('loaded role profiles, squad memory, banner display, zones, conversion and support','loaded persistent squad slots, conversion maps and tactical policy')
p.write_text(s)
