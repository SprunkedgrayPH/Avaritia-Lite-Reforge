package reforge;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.network.NetworkHooks;

/** A black hole that grows to ten blocks wide, eats what it touches, then snaps shut and explodes. */
public class GapingVoid extends Entity implements BlackHole {
    public static final int LIFETIME = 186;
    private static final double COLLAPSE = 0.95;
    private static final double MAX_DIAMETER = 10.0;
    private static final double PULL_RANGE = 20.0;
    private static final float TOUGHEST_BLOCK = 10.0F;
    private static final EntityDataAccessor<Integer> AGE = SynchedEntityData.defineId(GapingVoid.class, EntityDataSerializers.INT);

    /** Asked about every block, so land-claim mods can refuse. */
    @Nullable private Entity owner;

    public GapingVoid(EntityType<? extends GapingVoid> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static void open(Level level, Vec3 position, @Nullable Entity owner) {
        GapingVoid gapingVoid = new GapingVoid(Reforge.GAPING_VOID.get(), level);
        gapingVoid.setPos(position);
        gapingVoid.owner = owner;
        level.addFreshEntity(gapingVoid);
        level.playSound(null, position.x, position.y, position.z, Reforge.GAPING_VOID_SOUND.get(), SoundSource.HOSTILE, 8.0F, 1.0F);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(AGE, 0);
    }

    @Override
    public void tick() {
        super.tick();
        int age = entityData.get(AGE);
        double radius = diameterAt(age) / 2.0;
        pull(radius);
        if (level() instanceof ServerLevel serverLevel) {
            if (age >= LIFETIME) {
                discard();
                level().explode(this, getX(), getY(), getZ(), 6.0F, true, Level.ExplosionInteraction.MOB);
                return;
            }
            entityData.set(AGE, age + 1);
            bite(radius * 0.95);
            if (age % 10 == 0) {
                eatBlocks(serverLevel, radius * 0.95);
            }
        } else {
            for (int count = 0; count < 50; count++) {
                Vec3 direction = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
                Vec3 start = position().add(direction.scale(Math.max(0.0, radius - 0.2)));
                level().addParticle(ParticleTypes.PORTAL, true, start.x, start.y, start.z, direction.x * 4.5, direction.y * 4.5, direction.z * 4.5);
            }
        }
    }

    /** Runs on both sides, because a player's own game decides how they move. */
    private void pull(double radius) {
        for (Entity entity : level().getEntities(this, new AABB(position(), position()).inflate(PULL_RANGE))) {
            Vec3 toCenter = position().subtract(entity.position());
            double distance = toCenter.length();
            if (distance > PULL_RANGE || distance < 0.01 || entity.isSpectator() || entity instanceof Player player && player.getAbilities().flying && player.isCreative()) {
                continue;
            }
            double closeness = 1.0 - distance / PULL_RANGE;
            entity.setDeltaMovement(entity.getDeltaMovement().add(toCenter.scale(closeness * closeness * 0.075 * radius / distance)));
        }
    }

    private void bite(double range) {
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(range))) {
            if (victim.distanceTo(this) <= range) {
                victim.hurt(damageSources().fellOutOfWorld(), 3.0F);
            }
        }
    }

    private void eatBlocks(ServerLevel level, double range) {
        if (!ForgeEventFactory.getMobGriefingEvent(level, this)) {
            return;
        }
        int reach = (int) Math.round(range);
        BlockPos center = blockPosition();
        for (BlockPos cursor : BlockPos.betweenClosed(center.offset(-reach, -reach, -reach), center.offset(reach, reach, reach))) {
            BlockState state = level.getBlockState(cursor);
            if (state.isAir() || cursor.distSqr(center) > range * range || state.getBlock().getExplosionResistance() > TOUGHEST_BLOCK) {
                continue;
            }
            BlockPos pos = cursor.immutable();
            if (!(owner instanceof ServerPlayer player)
                    || level.mayInteract(player, pos) && ForgeHooks.onBlockBreakEvent(level, player.gameMode.getGameModeForPlayer(), player, pos) != -1) {
                level.destroyBlock(pos, true, this);
            }
        }
    }

    private static double diameterAt(double age) {
        double life = Math.min(1.0, age / LIFETIME);
        double size = life < COLLAPSE ? 0.005 + ease(life / COLLAPSE) * 0.995 : ease(1.0 - (life - COLLAPSE) / (1.0 - COLLAPSE));
        return MAX_DIAMETER * size;
    }

    private static double ease(double progress) {
        return Math.sqrt(1.0 - (progress - 1.0) * (progress - 1.0));
    }

    @Override
    public float diameter(float partialTick) {
        return (float) diameterAt(entityData.get(AGE) + partialTick);
    }

    @Override
    public float centerHeight(float partialTick) {
        return 0.0F;
    }

    /** It flashes white as it opens and as it collapses. */
    @Override
    public float whiteness(float partialTick) {
        double life = Math.min(1.0, (entityData.get(AGE) + partialTick) / LIFETIME);
        return (float) Math.max(Math.max(0.0, (life - COLLAPSE) / (1.0 - COLLAPSE)), 1.0 - life * 30.0);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(AGE, tag.getInt("Age"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Age", entityData.get(AGE));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
