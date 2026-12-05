// alpha.5: independent tactical policy; no Minecraft APIs or third-party code.
;(function () {
  function side(uuid) {
    var n=0;for(var i=0;i<uuid.length;i++)n=(n+uuid.charCodeAt(i))%2
    return n===0?1:-1
  }
  function movement(o) {
    if(!o||o.distance<9||o.distance>256||(!o.partner&&!o.rallied&&!o.marked))return null
    var s=side(o.uuid||'')
    if(o.tactic==='guard'&&o.leaderDistance>36)return {kind:'guard'}
    if(o.tactic==='sniper'&&o.distance<64)return {kind:'step',distance:3,away:true,side:0}
    if(o.tactic==='suppress'&&o.partner)return {kind:'step',distance:0,away:false,side:s*2}
    if(o.tactic==='flank'||o.tactic==='control')return {kind:'step',distance:2,away:false,side:s*3}
    if(o.tactic==='assault'&&o.partner)return {kind:'step',distance:3,away:false,side:0}
    return null
  }
  function bossOptions(id,phase,dist,zones,elder) {
    if(phase<2||dist>256)return []
    var a=[]
    if(id==='mutantmonsters:mutant_zombie'){
      if(phase>=3&&dist<=64)a.push('repel')
      if(phase>=4&&dist<=64&&zones)a.push('void_zone')
      a.push('rally')
    }else if(id==='mutantmonsters:mutant_skeleton'){
      if(phase>=3&&dist<=144)a.push('mark')
      if(phase>=4&&dist<=100&&zones)a.push('frost_zone')
      a.push('rally')
    }else if(id==='minecraft:warden'&&phase>=3&&dist<=64){
      a.push('repel');if(phase>=4&&zones)a.push('void_zone')
    }else if(id==='minecraft:elder_guardian'&&elder){
      if(phase>=3&&dist<=100&&zones)a.push('void_zone');a.push('rally')
    }
    return a
  }
  function nextSkill(options,last) {
    if(!options.length)return null
    var i=options.indexOf(last);return options[(i+1)%options.length]
  }
  var bossTitles={'mutantmonsters:mutant_zombie':'尸骸暴君','mutantmonsters:mutant_skeleton':'白骨君王','minecraft:warden':'深渊守望者','minecraft:elder_guardian':'深海君主'}
  function bossPhase(hp,previous){
    hp=isFinite(hp)?Math.max(0,Math.min(1,hp)):0
    var now=hp>.75?1:hp>.5?2:hp>.25?3:4
    return Math.max(now,Math.max(1,Math.min(4,Math.floor(Number(previous)||1))))
  }
  function bossTitle(id,phase){return (bossTitles[id]||id)+' · 阶段 '+Math.max(1,Math.min(4,Math.floor(Number(phase)||1)))+'/4'}
  global.tlnCombatTactics={movement:movement,bossOptions:bossOptions,nextSkill:nextSkill,bossPhase:bossPhase,bossTitle:bossTitle}
})()
