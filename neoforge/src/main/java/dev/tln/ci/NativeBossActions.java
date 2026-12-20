package dev.tln.ci;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import java.util.Comparator;
import java.util.Set;

/** Distinct Boss actions that preserve native attack and revival systems. */
public final class NativeBossActions {
    private static final Set<String> MINIONS=Set.of("minecraft:zombie","minecraft:husk","minecraft:zombie_villager");
    private NativeBossActions(){}
    /** Grip shape for the two knockback skills: sign selects away-from-caster (+) or dragged-in (-). */
    static double grip(String profile){
        return switch(profile){
            case "elder_reverse"->.35;
            case "mutant_grab"->-.45;
            default->0;
        };
    }
    // The warden's roar staggered its prey with a native knockback too, but it wrote that burst as a
    // bare inline literal while the two grip skills already read their shove from grip(profile), so the
    // roar's push was the last anonymous knockback among the boss skills. The roar now reads its own
    // outward burst from one pure mapping — always away from the caster, never a drag — so the stagger
    // is a skill property rather than a magic number. Pure mapping so a test can assert it differs from
    // the two grips; the native knockback and the slow stay authoritative and no damage or attribute is
    // written.
    record Roar(double push){}
    static Roar roar(String profile){
        return switch(profile){
            case "warden_roar"->new Roar(.6);   // the roar bursts prey straight outward, hardest of the boss shoves
            default->new Roar(0);               // any other skill does not stagger
        };
    }
    // The roar's knockback already read roar(profile), but its SONIC_BOOM scatter still wrote bare
    // inline literals — one mote flung from .7 of the body height — the last anonymous particle
    // emission among the boss skills, while the cage, the ray, the soul bursts and the muster marks all
    // read authored records. The roar now reads its own authored burst from one pure mapping. Pure, so
    // a test can assert it differs from the other bursts; only the same native SONIC_BOOM particle is
    // sent and no damage, minion or attribute is written.
    record RoarBurst(int motes,double height){}
    static RoarBurst roarBurst(String profile){
        return switch(profile){
            case "warden_roar"->new RoarBurst(1,.7);   // one mote flung from chest height
            default->new RoarBurst(0,0);               // any other skill does not roar
        };
    }
    // Every boss skill used to write its native effect for one inline magic window — the warden's
    // darkness and burrow both ran 60t, its roar shared 40t with the two grips, and the sniff happened
    // to coincide with the cage at 100t — so the skills' windows were interchangeable even though the
    // skills themselves differ. Each skill now carries its own effect window (the elder water slows
    // keep the cage pinning far longer than the open pressure field), read by every timed effect the
    // skill writes and by its own self-buff. Pure mapping so a test can assert the windows differ; only
    // the same timed MobEffectInstance is applied and no damage, minion or attribute is written.
    static int duration(String profile){
        return switch(profile){
            case "warden_sniff"->110;      // the reveal-mark lingers longest
            case "elder_cage"->100;        // the cage pins prey far longer than the open field
            case "elder_ray"->84;
            case "warden_darkness"->70;
            case "warden_dig"->54;         // a quick burrow
            case "elder_reverse"->44;
            case "elder_pressure"->40;     // the open field releases sooner
            case "mutant_grab"->36;
            case "warden_roar"->34;        // a short stagger burst
            default->60;
        };
    }
    /** The tyrant's two undead calls used to carry inline magic numbers for how far they reach, how
     * many they muster and how long they hold. Each now reads its own signature: the broad horde
     * sweeps a wider net of its own summons for longer, while the tight guard call only re-points the
     * bodyguards standing next to it. Pure mapping so a test can assert the two differ; only the same
     * native order keys are written and no damage is ever written. */
    record Call(double radius,int count,int ticks){}
    static Call call(String profile){
        return switch(profile){
            case "mutant_horde"->new Call(musterReach("mutant_horde"),8,120);
            case "mutant_guard_call"->new Call(8,4,100);
            default->null;
        };
    }
    // The tyrant's two minion-dependent skills each gated their eligibility on a bare inline scan
    // radius — the broad horde swept a twelve-block net while the corpse consume reached only five —
    // so the two gates were anonymous numbers even though every other tyrant shape (call, muster,
    // range, duration) already reads its own record. Each now reads its own muster reach from one pure
    // mapping, shared by the eligibility gate, the horde's command radius and the consume action so the
    // skill's reach is authored once. Pure so a test can assert the two differ; only a read-only
    // membership query, no attribute or damage is written.
    static double musterReach(String profile){
        return switch(profile){
            case "mutant_horde"->12;    // the broad horde sweeps the widest net of its own summons
            case "mutant_consume"->5;   // the corpse consume reaches only the closest bodyguard
            default->0;                 // a skill that commands no minions scans none
        };
    }
    // The tyrant's two muster skills already differ in how far they reach, how many undead they gather
    // and how long they hold — but both marked every re-ordered minion with the identical inline
    // six-mote ENCHANT burst, so the tight bodyguard call and the broad horde read exactly the same at
    // the minion. Each muster now marks its own way: the wide horde flares brighter across its net
    // while the close guard call taps a fainter mark. Pure mapping so a test can assert the two differ;
    // only the same ENCHANT mote type is ever sent and no damage, minion or attribute is written.
    record Muster(int motes){}
    static Muster muster(String profile){
        return switch(profile){
            case "mutant_horde"->new Muster(8);        // the broad net flares brightest
            case "mutant_guard_call"->new Muster(4);   // the tight bodyguard taps a faint mark
            default->new Muster(6);
        };
    }
    // The tyrant's two muster skills already differ in how far they reach, how many they gather, how long
    // they hold and how many motes they mark with — but both marked every re-ordered minion at the
    // identical +1 body offset over the very same .3-wide ENCHANT scatter at .02, so the tight bodyguard
    // call and the broad horde read the same at the minion even though muster(profile) had already given
    // each its own mote count. Each now marks its own way. Pure mapping so a test can assert the two
    // differ; only the same ENCHANT mote type is ever sent and no damage, minion or attribute is written.
    record MusterMark(double height,double spread,double speed){}
    static MusterMark musterMark(String profile){
        return switch(profile){
            case "mutant_horde"->new MusterMark(1.0,.34,.024);      // the broad net flares wider and faster
            case "mutant_guard_call"->new MusterMark(.85,.24,.016); // the tight bodyguard taps a fainter mark
            default->new MusterMark(1.0,.3,.02);                    // any other skill keeps the baseline mark
        };
    }
    // The warden's two reveal skills both funnelled into one identical soul-particle call: the sniff's
    // reveal pulse and the burrow's dig scatter each sent ParticleTypes.SCULK_SOUL with only anonymous
    // inline literals to tell them apart, so the two states read as the same effect. Each skill now
    // reads its own burst from one pure mapping — the sniff fans its reveal pulse wider, the burrow
    // scatters tighter — while the particle type, height and offset are unchanged. Pure mapping so a
    // test can assert the two differ; only the same native SCULK_SOUL particle is sent and no damage or
    // attribute is written.
    record SoulBurst(int motes){}
    static SoulBurst soulBurst(String profile){
        return switch(profile){
            case "warden_sniff"->new SoulBurst(14);   // the reveal pulse fans widest
            case "warden_dig"->new SoulBurst(10);     // the burrow scatter is tighter
            default->new SoulBurst(12);               // any other state keeps the baseline
        };
    }
    // The warden's burrow scattered its souls through one more anonymous number too: the sniff and the
    // burrow both already read their authored SoulBurst counts, but the burrow alone emitted exactly one
    // soul mote at each of its emission points as a bare inline literal, so its per-point density stayed
    // a magic number while the elder's ray and the bonelord's orbit already read their own per-step and
    // per-layer densities. The burrow now reads its own authored per-point density from one pure
    // mapping. Pure so a test can assert it is its own density; only the same native SCULK_SOUL particle
    // is sent and no damage, minion or attribute is written.
    record SoulMote(int motes){}
    static SoulMote soulMote(String profile){
        return switch(profile){
            case "warden_dig"->new SoulMote(1);   // the burrow scatters one soul at each emission point
            default->new SoulMote(0);             // any other emission confines to a single authored burst
        };
    }
    // The elder's pressure cage once hard-coded its shape inline — an identical twelve-point BUBBLE ring
    // at a fixed two-block radius with four motes per point — the exact analogue of the evoker's authored
    // fang ring, yet it alone kept anonymous literals. The cage now reads its own authored ring from one
    // pure mapping, so the point count, radius and mote count are a skill property rather than bare
    // numbers. Pure mapping so a test can assert the cage differs from the evoker's fang ring; only the
    // same native BUBBLE particle is emitted and no damage, block placement or teleport is ever written.
    record Cage(int points,double radius,int motes){}
    static Cage cage(String profile){
        return switch(profile){
            case "elder_cage"->new Cage(12,2.0,4);   // the elder pins prey inside a twelve-point bubble ring
            default->new Cage(0,0,0);                // any other skill lays no cage
        };
    }
    // The elder's pressure cage and the watcher's burrow scatter were the last two boss emissions that
    // still anchored their particles with a bare inline rise — the cage hoisted its bubble ring a flat
    // .7 above the prey's feet, the burrow scattered its souls a mere .2 off the ground — even though
    // every other boss emission (the roar, the ray, the soul bursts, the musters) already reads an
    // authored record. Each now reads its own authored rise from one pure mapping. Pure so a test can
    // assert the two differ; only the same native BUBBLE and SCULK_SOUL particles are emitted and no
    // damage, minion or attribute is written.
    static double anchorRise(String profile){
        return switch(profile){
            case "elder_cage"->.7;    // the cage hoists its bubble ring to chest height
            case "warden_dig"->.2;    // the burrow scatters its souls low off the ground
            default->0;               // any other skill anchors at the feet
        };
    }
    // The elder's pressure cage and the watcher's two soul emissions all sized their native particle
    // scatter with bare inline literals — the cage's bubble ring only bobbed its points vertically
    // (.4), the sniff's reveal fanned uniformly (.4/.4/.4 at .02) and the burrow scattered a near-flat
    // .05 at .01 — so two different boss skills (the cage and the sniff) shared the exact same .4 spread
    // and the burrow's tight flare stayed anonymous. Each now reads its own authored scatter from one
    // pure mapping. Pure so a test can assert the three differ; only the same native BUBBLE and
    // SCULK_SOUL particles are emitted and no damage, minion or attribute is written.
    record Scatter(double x,double y,double z,double speed){}
    static Scatter scatter(String profile){
        return switch(profile){
            case "elder_cage"->new Scatter(0,.4,0,0);       // the bubble ring only bobs on its vertical axis
            case "warden_sniff"->new Scatter(.4,.4,.4,.02); // the reveal fans uniformly off the prey's frame
            case "warden_dig"->new Scatter(0,.05,0,.01);    // the burrow scatters a near-flat, slow flare
            default->new Scatter(0,0,0,0);                  // any other skill emits a single confined mote
        };
    }
    // The watcher's burrow and the elder's pressure cage both scattered their native souls and bubbles
    // through the authored Scatter record, but the burrow alone also jittered every emission point
    // laterally with a bare inline nextDouble() spread — a one-and-a-half-block burrow mouth — while
    // the cage, the sniff and every other emitter seeded each mote exactly on its authored ring or
    // point. The burrow now reads its own lateral jitter from one pure mapping, so the scatter width is
    // a skill property rather than a magic number. Pure so a test can assert it differs from the
    // confined emitters; only the same native SCULK_SOUL particle is sent and no damage or attribute is
    // ever written.
    record Jitter(double lateral){}
    static Jitter jitter(String profile){
        return switch(profile){
            case "warden_dig"->new Jitter(1.5);   // the burrow flings its souls across a wide burrow mouth
            default->new Jitter(0);               // any other emission seeds exactly on its authored point
        };
    }
    // The elder's ray draws a visible particle beam from its chest to the prey, but it sized that beam
    // with bare inline literals — a step count clamped between four and twenty-four at two steps per
    // block — the same elder kit whose pressure cage already reads its own authored Cage record (and
    // mirrors the evoker's fang ring), yet the ray's beam resolution alone stayed anonymous. The ray now
    // reads its own authored beam signature from one pure mapping. Pure so a test can assert it differs
    // from the cage ring; only the same ELECTRIC_SPARK beam is emitted and no projectile, terrain change
    // or damage is ever written.
    // The elder's ray already read its beam resolution — a step count clamped between four and
    // twenty-four at two per block — but still emitted exactly one ELECTRIC_SPARK mote per step as a
    // bare inline literal, so the beam's density stayed a magic number while every other boss emission
    // (the cage, the bursts, the musters, the burrow scatter) already reads an authored record. The ray
    // now reads its own authored per-step mote count from the same pure mapping. Pure so a test can
    // assert it is its own density; only the same native ELECTRIC_SPARK beam is emitted and no
    // projectile, terrain change or damage is ever written.
    record Ray(int floor,int cap,int perBlock,int motes){}
    static Ray ray(String profile){
        return switch(profile){
            case "elder_ray"->new Ray(4,24,2,1);   // a checked beam, four to twenty-four steps at two per block, one mote each
            default->new Ray(0,0,0,0);             // any other skill draws no beam
        };
    }
    // The elder's ray and the watcher's sniff both anchored their native particle work at the identical
    // .6-of-body band — the ray throwing its beam from the caster's chest to the prey's, the sniff pulsing
    // its soul reveal from the prey's frame — so two different boss skills read the same emit height even
    // though each already carries its own beam resolution and soul-burst shape. Each now anchors from its
    // own band. Pure mapping so a test can assert the two differ; only the same native ELECTRIC_SPARK beam
    // and SCULK_SOUL reveal are emitted and no damage or attribute is written.
    static double emitBand(String profile){
        return switch(profile){
            case "elder_ray"->.64;     // the elder draws its beam a touch higher on the frame
            case "warden_sniff"->.56;  // the watcher pulses its reveal a touch lower
            default->.6;               // any other skill keeps the baseline band
        };
    }
    // Every boss skill used to engage over one identical reach: the watcher's four skills and the
    // elder's four were all offered (NativeBosses.options) and executed at the same 100 — a 10-block
    // envelope — so their engagement envelopes were interchangeable even though the skills themselves
    // differ. Each skill now carries its own reach in squared blocks, read by both the offer gate in
    // `options` and the execute gate here. Pure mapping so a test can assert the skills differ; no
    // damage, minion or attribute is written.
    static double range(String profile){
        return switch(profile){
            case "warden_sniff"->225;      // the watcher scents prey furthest
            case "warden_darkness"->169;
            case "warden_dig"->81;
            case "warden_roar"->64;        // the roar burst lands close
            case "elder_pressure"->196;    // the pressure field spreads widest
            case "elder_ray"->144;
            case "elder_reverse"->100;
            case "elder_cage"->49;         // the cage pins at close quarters
            case "mutant_horde"->144;
            case "mutant_guard_call"->100;
            case "mutant_consume"->64;
            case "mutant_grab"->16;
            default->-1;
        };
    }
    static boolean eligible(Mob source,LivingEntity target,String profile){
        if(source.getTarget()!=target||!NativeSkills.enemy(source,target))return false;
        String id=NativeBosses.id(source);
        return switch(profile){
            case "warden_darkness","warden_roar","warden_sniff","warden_dig"->id.equals(NativeBosses.WARDEN);
            case "elder_pressure","elder_reverse","elder_cage"->id.equals(NativeBosses.ELDER)&&NativeConfig.option("tln.ci.elderUtility",true,NativeConfig.ELDER_UTILITY)&&source.isInWater()&&target.isInWater();
            case "elder_ray"->id.equals(NativeBosses.ELDER)&&NativeConfig.option("tln.ci.elderUtility",true,NativeConfig.ELDER_UTILITY);
            case "mutant_grab","mutant_guard_call"->id.equals(NativeBosses.MUTANT_ZOMBIE);
            case "mutant_horde"->id.equals(NativeBosses.MUTANT_ZOMBIE)&&!NativeMutantCompat.minions(source,musterReach("mutant_horde")).isEmpty();
            case "mutant_consume"->id.equals(NativeBosses.MUTANT_ZOMBIE)&&!source.isOnFire()&&source.getHealth()<source.getMaxHealth()&&!NativeMutantCompat.minions(source,musterReach("mutant_consume")).isEmpty();
            default->false;
        };
    }
    static boolean execute(Mob source,LivingEntity target,String profile){
        if(!eligible(source,target,profile)||source.distanceToSqr(target)>range(profile))return false;
        var level=(ServerLevel)source.level();
        switch(profile){
            case "warden_darkness"->{
                return NativeSkills.effect(source,target,MobEffects.DARKNESS,duration(profile));
            }
            case "warden_roar"->{
                if(!NativeSkills.effect(source,target,MobEffects.MOVEMENT_SLOWDOWN,duration(profile)))return false;
                double push=roar(profile).push();
                if(!target.isPassenger()&&push!=0)target.knockback(push,source.getX()-target.getX(),source.getZ()-target.getZ());
                var burst=roarBurst(profile);
                level.sendParticles(ParticleTypes.SONIC_BOOM,source.getX(),source.getY()+source.getBbHeight()*burst.height(),source.getZ(),burst.motes(),0,0,0,0);
                return true;
            }
            case "mutant_consume"->{return NativeMutantCompat.sacrifice(source);}
            case "elder_cage"->{
                if(!NativeSkills.effect(source,target,MobEffects.MOVEMENT_SLOWDOWN,duration(profile)))return false;
                // Particle pressure cage, no block placement or player teleport.
                var cage=cage(profile);var sc=scatter(profile);
                for(int i=0;i<cage.points();i++){double angle=i*(2*Math.PI/cage.points());level.sendParticles(ParticleTypes.BUBBLE,target.getX()+Math.cos(angle)*cage.radius(),target.getY()+anchorRise(profile),target.getZ()+Math.sin(angle)*cage.radius(),cage.motes(),sc.x(),sc.y(),sc.z(),sc.speed());}
                return true;
            }
            case "elder_pressure"->{
                return NativeSkills.effect(source,target,MobEffects.MOVEMENT_SLOWDOWN,duration(profile));
            }
            case "elder_ray"->{
                // Elder-only mining-fatigue ray: a visible particle beam, no projectile entity or
                // terrain change, so native attacks and the Boss AI Tweaks bar stay authoritative.
                if(!NativeSkills.effect(source,target,MobEffects.DIG_SLOWDOWN,duration(profile)))return false;
                var from=source.position().add(0,source.getBbHeight()*emitBand(profile),0);
                var dir=target.position().add(0,target.getBbHeight()*emitBand(profile),0).subtract(from);
                var beam=ray(profile);
                int steps=(int)Math.min(beam.cap(),Math.max(beam.floor(),dir.length()*beam.perBlock()));
                for(int i=1;i<=steps;i++){
                    var p=from.add(dir.scale(i/(double)steps));
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK,p.x,p.y,p.z,beam.motes(),0,0,0,0);
                }
                return true;
            }
            case "elder_reverse","mutant_grab"->{
                if(!NativeSkills.effect(source,target,MobEffects.MOVEMENT_SLOWDOWN,duration(profile)))return false;
                double grip=grip(profile);
                if(!target.isPassenger()&&grip!=0){
                    double sign=Math.signum(grip);
                    target.knockback(Math.abs(grip),sign*(target.getX()-source.getX()),sign*(target.getZ()-source.getZ()));
                }
                return true;
            }
            case "warden_sniff"->{
                // Sniffing state: the warden locates its prey, revealing the target with a soul pulse.
                if(!NativeSkills.effect(source,target,MobEffects.GLOWING,duration(profile)))return false;
                var sc=scatter(profile);
                level.sendParticles(ParticleTypes.SCULK_SOUL,target.getX(),target.getY()+target.getBbHeight()*emitBand(profile),target.getZ(),soulBurst(profile).motes(),sc.x(),sc.y(),sc.z(),sc.speed());
                return true;
            }
            case "warden_dig"->{
                // Digging/emerging state: the warden briefly burrows, gaining speed while untracked.
                // Self-buffs only; no base attribute change and no terrain edit.
                source.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY,duration(profile),0,false,false,false));
                source.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,duration(profile),0,false,false,false));
                var sc=scatter(profile);var jit=jitter(profile);
                for(int i=0;i<soulBurst(profile).motes();i++)level.sendParticles(ParticleTypes.SCULK_SOUL,source.getX()+(source.getRandom().nextDouble()-.5)*jit.lateral(),source.getY()+anchorRise(profile),source.getZ()+(source.getRandom().nextDouble()-.5)*jit.lateral(),soulMote(profile).motes(),sc.x(),sc.y(),sc.z(),sc.speed());
                return true;
            }
            case "mutant_horde"->{
                // Broader undead horde call: wider radius and includes idle minions, unlike guard_call.
                var call=call(profile);
                return call!=null&&NativeMutantCompat.horde(source,target,call.radius(),call.count(),call.ticks())>0;
            }
            case "mutant_guard_call"->{
                // Existing undead only; no extra minion creation or duplicate drops.
                var call=call(profile);
                if(call==null)return false;
                var minions=level.getEntitiesOfClass(Mob.class,source.getBoundingBox().inflate(call.radius()),m->m!=source&&m.isAlive()&&MINIONS.contains(NativeBosses.id(m))&&m.getTarget()==target&&m.distanceToSqr(source)<=call.radius()*call.radius()&&NativeSkills.enemy(m,target));
                minions.sort(Comparator.comparingDouble(m->m.distanceToSqr(source)));
                int count=0;
                var mark=musterMark(profile);
                for(var minion:minions){
                    if(count>=call.count())break;
                    var n=minion.getPersistentData();
                    n.putUUID(NativeTactics.ORDER_TARGET,target.getUUID());n.putLong(NativeTactics.ORDER_UNTIL,level.getGameTime()+call.ticks());
                    level.sendParticles(ParticleTypes.ENCHANT,minion.getX(),minion.getY()+mark.height(),minion.getZ(),muster(profile).motes(),mark.spread(),mark.spread(),mark.spread(),mark.speed());count++;
                }
                return count>0;
            }
            default->{return false;}
        }
    }
}
