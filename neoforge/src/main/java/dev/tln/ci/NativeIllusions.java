package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import java.util.*;
import java.util.function.Predicate;

/** Actual short-lived, attackable visual doubles; no AI, loot, equipment or extra attacks. */
public final class NativeIllusions {
    static final String OWNER="tln_ci_native_illusion_owner", UNTIL="tln_ci_native_illusion_until", SPECIES="tln_ci_native_illusion_species";
    private static final int MAX=32;
    private final Map<UUID,Mob> active=new LinkedHashMap<>();
    private final List<Mob> stale=new ArrayList<>();
    private static final Set<String> TYPES=Set.of("minecraft:enderman","minecraft:evoker","minecraft:vex",NativeBosses.MUTANT_SKELETON,NativeBosses.ELDER);
    boolean supported(Mob source){return TYPES.contains(NativeBosses.id(source));}
    static boolean illusion(Entity e){return e.getPersistentData().hasUUID(OWNER);}
    // Per-species illusion silhouette, in the caster's local frame as (right, up, forward). The
    // enderman blinks its doubles in on the flanks, the evoker fans them forward as a caster, and
    // the vex scatters them overhead. The two boss illusions were left on the default silhouette and
    // so shared one another's; the mutant skeleton now fans its bone phantoms forward as a necromancer
    // while the elder guardian throws its doubles wide to the water flanks. Pure: no world access, so
    // the roles stay independently testable.
    static Vec3 illusionOffset(String species){
        return switch(species){
            case "minecraft:enderman"->new Vec3(2.5,0,0);
            case "minecraft:evoker"->new Vec3(2.5,0,1.5);
            case "minecraft:vex"->new Vec3(1.5,1.5,0);
            case NativeBosses.MUTANT_SKELETON->new Vec3(2.0,0,2.5);
            case NativeBosses.ELDER->new Vec3(4.0,0,0);
            default->new Vec3(2.5,0,0);
        };
    }
    // The enderman's doubles fade fast, the evoker sustains its illusion longest, the vex's last a
    // moment. The two boss illusions used to share the default lifetime; the bone phantom now lingers
    // longer and the elder guardian's water doubles last longest of all.
    static int illusionLifetime(String species){
        return switch(species){
            case "minecraft:enderman"->80;
            case "minecraft:evoker"->140;
            case "minecraft:vex"->60;
            case NativeBosses.MUTANT_SKELETON->120;
            case NativeBosses.ELDER->160;
            default->100;
        };
    }
    // The illusion's dissipate burst used to be one fixed 16-mote POOF for every species, so a
    // vanished enderman double and a vanished elder guardian double popped with the exact same
    // flourish. Each caster species now scatters its own number of motes on removal — the elder's
    // water doubles burst brightest, the bone phantoms next, the evoker a full fan, the enderman the
    // baseline and the vex the faintest — while the single POOF particle type, the 0.4/0.5/0.4 spread
    // and the discard are unchanged. Pure mapping so a test can assert the species differ; the
    // removal only emits the same native particle and discards the entity, so no damage, loot or
    // attribute is ever touched.
    static int poofBurst(String species){
        return switch(species){
            case NativeBosses.ELDER->24;                // the elder's water doubles burst brightest
            case NativeBosses.MUTANT_SKELETON->20;      // the bone phantoms next
            case "minecraft:evoker"->18;                // the evoker throws a full fan
            case "minecraft:enderman"->16;              // the enderman baseline blink pop
            case "minecraft:vex"->12;                   // the vex fades faintest
            default->16;
        };
    }
    // The illusion's dissipate burst also threw every species' motes over one identical .4 x .5 x .4
    // spread at speed .02 from the same chest-high .5 band, so a vanished enderman double and a
    // vanished elder double popped over the exact same envelope even though poofBurst had already given
    // each its own mote count. Each caster species now scatters its own. Pure mapping so a test can
    // assert the species differ; only the same native POOF particle is sent and no damage, loot or
    // attribute is ever touched.
    record PoofSpread(double x,double y,double z,double speed,double height){}
    static PoofSpread poofSpread(String species){
        return switch(species){
            case NativeBosses.ELDER->new PoofSpread(.55,.6,.55,.026,.56);            // the elder's water doubles burst widest
            case NativeBosses.MUTANT_SKELETON->new PoofSpread(.46,.5,.46,.023,.6);   // the bone phantoms next
            case "minecraft:evoker"->new PoofSpread(.42,.52,.42,.021,.52);           // the evoker throws a full fan
            case "minecraft:enderman"->new PoofSpread(.34,.44,.34,.018,.48);         // the enderman baseline blink pop
            case "minecraft:vex"->new PoofSpread(.26,.34,.26,.015,.42);              // the vex fades faintest
            default->new PoofSpread(.4,.5,.4,.02,.5);                                // any unlisted caster keeps the baseline
        };
    }
    // The doubles were counted by one shared anonymous shape — `for(int side:new int[]{-1,1})` made
    // every caster blink exactly one double per flank — so the evoker's illusory fan, the elder's wide
    // doubles and the vex's overhead swarm all manifested the bare two the enderman blinks. Each
    // species now reads its own authored volley from one pure mapping: the elder throws the widest fan,
    // the evoker and the vex the next out, and the enderman, the bone phantom and every unlisted caster
    // keep the lone baseline double per flank, so the count is a species property rather than a bare
    // literal. Pure mapping so a test can assert the species differ; createChecked still only spawns
    // the same no-AI, no-drop native doubles and no damage or attribute is ever touched.
    record Volley(int perSide){}
    static Volley volley(String species){
        return switch(species){
            case NativeBosses.ELDER->new Volley(3);             // the elder throws its doubles widest
            case "minecraft:evoker"->new Volley(2);             // the caster fans a full volley forward
            case "minecraft:vex"->new Volley(2);                // the vex scatters a small swarm overhead
            case "minecraft:enderman"->new Volley(1);           // the enderman blinks a lone double per flank
            case NativeBosses.MUTANT_SKELETON->new Volley(1);   // the bone phantom blinks a lone double per flank
            default->new Volley(1);                             // any unlisted caster keeps the baseline pair
        };
    }
    void join(Entity entity,boolean loaded){
        if(entity instanceof Mob m&&illusion(m)&&loaded)stale.add(m);
    }
    boolean create(Mob source,LivingEntity target){
        if(!(source.level() instanceof ServerLevel level))return false;
        return createChecked(source,target,pos->NativeSquads.withinRegion(level,pos));
    }
    boolean createChecked(Mob source,LivingEntity target,Predicate<BlockPos> region){
        if(!supported(source)||illusion(source)||!NativeSkills.enemy(source,target)||active.size()>=MAX||!(source.level() instanceof ServerLevel level))return false;
        if(active.values().stream().anyMatch(m->m.getPersistentData().getUUID(OWNER).equals(source.getUUID())))return false;
        // Use vanilla skeleton as the mutant's bone phantom: never instantiate a second true mutant.
        EntityType<?> type=NativeBosses.id(source).equals(NativeBosses.MUTANT_SKELETON)?EntityType.SKELETON:
            NativeBosses.id(source).equals(NativeBosses.ELDER)?EntityType.GUARDIAN:source.getType();
        String species=NativeBosses.id(source);
        boolean water=species.equals(NativeBosses.ELDER),air=species.equals("minecraft:vex");
        var offset=illusionOffset(species);
        long until=level.getGameTime()+illusionLifetime(species);
        var fan=volley(species);
        int count=0;
        for(int side:new int[]{-1,1}){
            for(int rank=1;rank<=fan.perSide();rank++){
                if(active.size()>=MAX)break;
                var e=type.create(level);if(!(e instanceof Mob m))continue;
                double yaw=Math.toRadians(source.getYRot());
                double rx=Math.cos(yaw),rz=Math.sin(yaw),fx=-Math.sin(yaw),fz=Math.cos(yaw);
                double lateral=offset.x*side*rank;
                var at=source.position().add(rx*lateral+fx*offset.z,offset.y,rz*lateral+fz*offset.z);
                var pos=BlockPos.containing(at);
                if(!region.test(pos))continue;
                m.moveTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,source.getYRot(),0);
                if(water||air){if(!NativeMobility.volume(m,m.position(),water))continue;}
                else if(!NativeSquads.safeGround(level,pos)||!level.noCollision(m))continue;
                var n=m.getPersistentData();n.putUUID(OWNER,source.getUUID());n.putLong(UNTIL,until);n.putString(SPECIES,species);
                m.setNoAi(true);m.setSilent(true);m.setNoGravity(air||water);m.setCanPickUpLoot(false);
                // Empty entity, no finalizeSpawn or copied source NBT. Actual model, not a second combatant.
                for(var slot:List.of(EquipmentSlot.MAINHAND,EquipmentSlot.OFFHAND,EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET)){m.setItemSlot(slot,net.minecraft.world.item.ItemStack.EMPTY);m.setDropChance(slot,0);}
                if(level.addFreshEntity(m)){active.put(m.getUUID(),m);count++;}
            }
        }
        return count>0;
    }
    void tick(){
        for(var m:stale)if(!m.isRemoved())m.discard();stale.clear();
        for(var m:List.copyOf(active.values())){
            if(!(m.level() instanceof ServerLevel level)||m.isRemoved()||!m.isAlive()||
                level.getGameTime()>=m.getPersistentData().getLong(UNTIL)||
                !(level.getEntity(m.getPersistentData().getUUID(OWNER)) instanceof Mob owner)||!owner.isAlive())remove(m);
        }
    }
    void hit(Mob m){if(illusion(m))remove(m);}
    void leave(Entity e){active.remove(e.getUUID());}
    private void remove(Mob m){
        active.remove(m.getUUID());
        if(!m.isRemoved()){
            String species=m.getPersistentData().getString(SPECIES);
            if(m.level() instanceof ServerLevel l){var s=poofSpread(species);l.sendParticles(ParticleTypes.POOF,m.getX(),m.getY()+m.getBbHeight()*s.height(),m.getZ(),poofBurst(species),s.x(),s.y(),s.z(),s.speed());}
            m.discard();
        }
    }
    void clear(){for(var m:List.copyOf(active.values()))remove(m);stale.clear();}
}
