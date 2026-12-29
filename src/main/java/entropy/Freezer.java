package entropy;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Stops entities from ticking for a while, then gives them back the motion they had. */
@Mod.EventBusSubscriber(modid = Entropy.MOD_ID)
public class Freezer {
    private static final String FROZEN = "entropy:frozen";

    private static final Map<Entity, Long> THAW_TIMES = new HashMap<>();

    public static void freeze(Entity entity, int ticks) {
        CompoundTag data = entity.getPersistentData();
        if (!data.contains(FROZEN)) {
            Vec3 velocity = entity.getDeltaMovement();
            CompoundTag before = new CompoundTag();
            before.putDouble("X", velocity.x);
            before.putDouble("Y", velocity.y);
            before.putDouble("Z", velocity.z);
            before.putBoolean("NoGravity", entity.isNoGravity());
            data.put(FROZEN, before);
        }
        // The client keeps simulating the entity, so it must see no motion and no gravity.
        entity.setDeltaMovement(Vec3.ZERO);
        entity.setNoGravity(true);
        entity.hasImpulse = true;
        entity.canUpdate(false);
        THAW_TIMES.put(entity, entity.level().getGameTime() + ticks);
    }

    public static boolean isFrozen(Entity entity) {
        return entity.getPersistentData().contains(FROZEN);
    }

    private static void thaw(Entity entity) {
        CompoundTag before = entity.getPersistentData().getCompound(FROZEN);
        entity.getPersistentData().remove(FROZEN);
        entity.setDeltaMovement(before.getDouble("X"), before.getDouble("Y"), before.getDouble("Z"));
        entity.setNoGravity(before.getBoolean("NoGravity"));
        entity.hasImpulse = true;
        entity.canUpdate(true);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        for (Iterator<Map.Entry<Entity, Long>> iterator = THAW_TIMES.entrySet().iterator(); iterator.hasNext(); ) {
            Map.Entry<Entity, Long> entry = iterator.next();
            Entity entity = entry.getKey();
            if (entity.isRemoved() || !isFrozen(entity)) {
                iterator.remove();
            } else if (entity.level().getGameTime() >= entry.getValue()) {
                thaw(entity);
                iterator.remove();
            } else {
                // Normally counts down in the entity's own tick; without this, only the first hit would land.
                entity.invulnerableTime = 0;
            }
        }
    }

    /** A dead mob has to tick to play its death animation and disappear. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (isFrozen(event.getEntity())) {
            thaw(event.getEntity());
        }
    }

    /** Entities saved while frozen would otherwise stay frozen forever. */
    @SubscribeEvent
    public static void onJoinLevel(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide && isFrozen(event.getEntity())) {
            thaw(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        THAW_TIMES.clear();
    }
}
