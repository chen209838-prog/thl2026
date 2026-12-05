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
    static final String OWNER="tln_ci_native_illusion_owner", UNTIL="tln_ci_native_illusion_until";
    private static final int MAX=32;
    private final Map<UUID,Mob> active=new LinkedHashMap<>();
    private final List<Mob> stale=new ArrayList<>();
    private static final Set<String> TYPES=Set.of("minecraft:enderman","minecraft:evoker","minecraft:vex",NativeBosses.MUTANT_SKELETON,NativeBosses.ELDER);
    boolean supported(Mob source){return TYPES.contains(NativeBosses.id(source));}
    static boolean illusion(Entity e){return e.getPersistentData().hasUUID(OWNER);}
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
        boolean water=NativeBosses.id(source).equals(NativeBosses.ELDER),air=NativeBosses.id(source).equals("minecraft:vex");
        int count=0;
        for(int side:new int[]{-1,1}){
            if(active.size()>=MAX)break;
            var e=type.create(level);if(!(e instanceof Mob m))continue;
            double yaw=Math.toRadians(source.getYRot());
            var at=source.position().add(Math.cos(yaw)*2.5*side,0,Math.sin(yaw)*2.5*side);
            var pos=BlockPos.containing(at);
            if(!region.test(pos))continue;
            m.moveTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,source.getYRot(),0);
            if(water||air){if(!NativeMobility.volume(m,m.position(),water))continue;}
            else if(!NativeSquads.safeGround(level,pos)||!level.noCollision(m))continue;
            var n=m.getPersistentData();n.putUUID(OWNER,source.getUUID());n.putLong(UNTIL,level.getGameTime()+100);
            m.setNoAi(true);m.setSilent(true);m.setNoGravity(air||water);m.setCanPickUpLoot(false);
            // Empty entity, no finalizeSpawn or copied source NBT. Actual model, not a second combatant.
            for(var slot:List.of(EquipmentSlot.MAINHAND,EquipmentSlot.OFFHAND,EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET)){m.setItemSlot(slot,net.minecraft.world.item.ItemStack.EMPTY);m.setDropChance(slot,0);}
            if(level.addFreshEntity(m)){active.put(m.getUUID(),m);count++;}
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
            if(m.level() instanceof ServerLevel l)l.sendParticles(ParticleTypes.POOF,m.getX(),m.getY()+m.getBbHeight()*.5,m.getZ(),16,.4,.5,.4,.02);
            m.discard();
        }
    }
    void clear(){for(var m:List.copyOf(active.values()))remove(m);stale.clear();}
}
