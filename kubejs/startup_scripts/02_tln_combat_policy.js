// TLN CI alpha.4: persistent squad slot policy and explicit conversion mapping.
// This module has no Minecraft imports; the caller supplies CompoundTag objects.
;(function () {
  var maps = {
    'minecraft:piglin>minecraft:zombified_piglin': {captain:'captain',assault:'blood',crossbow:'hunter',heavy:'guard',hunter:'revenge'},
    'minecraft:piglin_brute>minecraft:zombified_piglin': {captain:'captain',berserker:'revenge',guard:'guard',breaker:'blood',executioner:'hunter'},
    'minecraft:hoglin>minecraft:zoglin': {chief:'chief',ram:'breaker',rage:'rage',brood:'shock',ambush:'hunter'}
  }
  var pairs = {
    assault:['suppress','ranged_control','control','breach'],
    control:['assault','sniper','flank'],
    guard:['medic','support','command','sniper','suppress'],
    breach:['assault','guard','suppress'],
    sniper:['control','guard','ranged_control'],
    suppress:['assault','breach','flank'],
    flank:['control','suppress','ranged_control'],
    ranged_control:['assault','sniper','flank'],
    medic:['guard'],support:['guard','assault'],command:['guard']
  }
  function conversion(from,to,old,destination) {
    if (!old || !destination) return null
    var map=maps[from+'>'+to], wanted=map ? map[old] : old
    return destination.roles.find(function(r){return r.id===wanted}) || null
  }
  function compatible(a,b) {return !!(pairs[a] && pairs[a].indexOf(b)>=0)}
  function manifest(data,leader) {
    if(!leader || !data.contains(leader)) return null
    return data.getCompound(leader)
  }
  function open(data,leader,limit,empty) {
    if(!leader) return false
    if(data.contains(leader)) return true
    if(data.size()>=limit) return false
    data.put(leader,empty);return true
  }
  function claim(data,leader,role,member,allowed) {
    var slots=manifest(data,leader)
    if(!slots||!member||member===leader||allowed.indexOf(role)<0) return false
    if(slots.contains(role)) return slots.getString(role)===member
    for(var i=0;i<allowed.length;i++) if(slots.getString(allowed[i])===member) return false
    slots.putString(role,member);data.put(leader,slots);return true
  }
  function release(data,leader,role,member) {
    var slots=manifest(data,leader)
    if(!slots||!member||slots.getString(role)!==member) return false
    slots.remove(role);data.put(leader,slots);return true
  }
  function transfer(data,leader,role,oldMember,newMember,allowed) {
    var slots=manifest(data,leader)
    if(!slots||!newMember||newMember===leader||allowed.indexOf(role)<0||slots.getString(role)!==oldMember) return false
    for(var i=0;i<allowed.length;i++) if(allowed[i]!==role&&slots.getString(allowed[i])===newMember) return false
    slots.putString(role,newMember);data.put(leader,slots);return true
  }
  function vacant(data,leader,role) {var slots=manifest(data,leader);return !!slots&&!slots.contains(role)}
  function close(data,leader) {if(data.contains(leader)) data.remove(leader)}
  global.tlnCombatPolicy={conversion:conversion,compatible:compatible,open:open,claim:claim,release:release,transfer:transfer,vacant:vacant,close:close}
})()
