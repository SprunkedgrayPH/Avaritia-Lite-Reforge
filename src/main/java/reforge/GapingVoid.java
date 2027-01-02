package reforge;

import net.minecraft.world.Explosion;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.IPacket;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.DamageSource;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.network.NetworkHooks;

/** A black hole that grows to ten blocks wide, eats what it touches, then snaps shut and explodes. */
@Mod.EventBusSubscriber(modid = Reforge.MOD_ID)
public class GapingVoid extends Entity implements BlackHole {
    public static final int LIFETIME = 186;
    private static final double COLLAPSE = 0.95;
    private static final double MAX_DIAMETER = 10.0;
    private static final double PULL_RANGE = 20.0;
    private static final float TOUGHEST_BLOCK = 10.0F;
    private static final DataParameter<Integer> AGE = EntityDataManager.defineId(GapingVoid.class, DataSerializers.INT);

    /** The one that is exploding right now. In this version an explosion doesn't tell what caused it. */
    @Nullable private static GapingVoid exploding;

    /** Whoever caused it. It may only break and hurt what they may; while they are offline, it breaks nothing. */
    @Nullable private UUID owner;

    public GapingVoid(EntityType<? extends GapingVoid> type, World level) {
        super(type, level);
        noPhysics = true;
    }

    public static void open(World level, Vec3d position, @Nullable Entity owner) {
        GapingVoid gapingVoid = new GapingVoid(Reforge.GAPING_VOID.get(), level);
        gapingVoid.setPos(position.x, position.y, position.z);
        gapingVoid.owner = owner == null ? null : owner.getUUID();
        level.addFreshEntity(gapingVoid);
        level.playSound(null, position.x, position.y, position.z, Reforge.GAPING_VOID_SOUND.get(), SoundCategory.HOSTILE, 8.0F, 1.0F);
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
        if (level instanceof ServerWorld) {
            ServerWorld serverLevel = (ServerWorld) level;
            if (age >= LIFETIME) {
                remove();
                exploding = this;
                serverLevel.explode(this, DamageSource.explosion(ownerPlayer(serverLevel)), getX(), getY(), getZ(), 6.0F, true,
                        ForgeEventFactory.getMobGriefingEvent(serverLevel, this) ? Explosion.Mode.DESTROY : Explosion.Mode.NONE);
                exploding = null;
                return;
            }
            entityData.set(AGE, age + 1);
            bite(serverLevel, radius * 0.95);
            if (age % 10 == 0) {
                eatBlocks(serverLevel, radius * 0.95);
            }
        } else {
            for (int count = 0; count < 50; count++) {
                Vec3d direction = new Vec3d(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
                Vec3d start = position().add(direction.scale(Math.max(0.0, radius - 0.2)));
                level.addParticle(ParticleTypes.PORTAL, true, start.x, start.y, start.z, direction.x * 4.5, direction.y * 4.5, direction.z * 4.5);
            }
        }
    }

    /** Runs on both sides, because a player's own game decides how they move. */
    private void pull(double radius) {
        for (Entity entity : level.getEntities(this, new AxisAlignedBB(position(), position()).inflate(PULL_RANGE))) {
            Vec3d toCenter = position().subtract(entity.position());
            double distance = toCenter.length();
            if (distance > PULL_RANGE || distance < 0.01 || entity.isSpectator() || entity instanceof PlayerEntity && ((PlayerEntity) entity).abilities.flying && ((PlayerEntity) entity).isCreative()) {
                continue;
            }
            double closeness = 1.0 - distance / PULL_RANGE;
            entity.setDeltaMovement(entity.getDeltaMovement().add(toCenter.scale(closeness * closeness * 0.075 * radius / distance)));
        }
    }

    /** The owner, or nobody while they are offline. */
    @Nullable
    private ServerPlayerEntity ownerPlayer(ServerWorld level) {
        return owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
    }

    /** Asks land-claim mods too. */
    private boolean mayBreak(ServerWorld level, BlockPos pos) {
        ServerPlayerEntity player = ownerPlayer(level);
        return player != null && level.mayInteract(player, pos)
                && ForgeHooks.onBlockBreakEvent(level, player.gameMode.getGameModeForPlayer(), player, pos) != -1;
    }

    /** Follows the server's PvP setting and teams. The owner is never safe from their own black hole. */
    private boolean mayHurt(ServerWorld level, Entity victim) {
        if (!(victim instanceof PlayerEntity) || ((PlayerEntity) victim).getUUID().equals(owner)) {
            return true;
        }
        PlayerEntity player = (PlayerEntity) victim;
        ServerPlayerEntity attacker = ownerPlayer(level);
        return attacker != null && attacker.canHarmPlayer(player);
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (exploding != null && event.getWorld() instanceof ServerWorld) {
            ServerWorld level = (ServerWorld) event.getWorld();
            GapingVoid gapingVoid = exploding;
            event.getAffectedBlocks().removeIf(pos -> !gapingVoid.mayBreak(level, pos));
            event.getAffectedEntities().removeIf(entity -> !gapingVoid.mayHurt(level, entity));
        }
    }

    private void bite(ServerWorld level, double range) {
        DamageSource source = DamageSource.indirectMagic(this, ownerPlayer(level));
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AxisAlignedBB(position(), position()).inflate(range))) {
            if (victim.distanceTo(this) <= range && mayHurt(level, victim)) {
                victim.hurt(source, 3.0F);
            }
        }
    }

    private void eatBlocks(ServerWorld level, double range) {
        if (!ForgeEventFactory.getMobGriefingEvent(level, this)) {
            return;
        }
        int reach = (int) Math.round(range);
        BlockPos center = new BlockPos(this);
        for (BlockPos cursor : BlockPos.betweenClosed(center.offset(-reach, -reach, -reach), center.offset(reach, reach, reach))) {
            BlockState state = level.getBlockState(cursor);
            if (state.isAir() || cursor.distSqr(center) > range * range || state.getBlock().getExplosionResistance() > TOUGHEST_BLOCK) {
                continue;
            }
            BlockPos pos = cursor.immutable();
            if (mayBreak(level, pos)) {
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
    protected void readAdditionalSaveData(CompoundNBT tag) {
        entityData.set(AGE, tag.getInt("Age"));
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    @Override
    protected void addAdditionalSaveData(CompoundNBT tag) {
        tag.putInt("Age", entityData.get(AGE));
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
    }

    @Override
    public IPacket<?> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
