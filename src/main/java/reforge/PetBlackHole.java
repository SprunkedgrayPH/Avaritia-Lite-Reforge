package reforge;

import net.minecraft.world.entity.animal.feline.CatSoundVariants;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.util.ProblemReporter;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.item.component.CustomData;
import java.util.function.Supplier;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** A black hole that follows its owner, grows on what the owner throws to it, and collapses if overfed and not calmed. */
@EventBusSubscriber(modid = Reforge.MOD_ID)
public class PetBlackHole extends Entity implements BlackHole {
    public static final int MAX_MASS = 4096;
    /** From this mass on it also hunts monsters. */
    public static final int HUNTING_MASS = 512;
    /** Any fuller than this and it starts to collapse. */
    public static final int FULL = 512;
    public static final int CALM = FULL / 2;
    public static final int COLLAPSE_TICKS = 200;
    public static final int FOOD_PER_SINGULARITY = 1024;
    private static final int RELIEF_PER_PAT = 64;
    private static final int TICKS_PER_DIGESTION = 4;
    private static final double PULL_RANGE = 8.0;
    private static final double TELEPORT_DISTANCE = 24.0;

    private static final EntityDataAccessor<Integer> MASS = SynchedEntityData.defineId(PetBlackHole.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COLLAPSING = SynchedEntityData.defineId(PetBlackHole.class, EntityDataSerializers.INT);

    @Nullable private UUID owner;
    private int fullness;
    private int towardsSingularity;

    public PetBlackHole(EntityType<? extends PetBlackHole> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public PetBlackHole(ServerPlayer owner) {
        this(Reforge.PET_BLACK_HOLE_ENTITY.get(), owner.level());
        this.owner = owner.getUUID();
        setPos(restingPlace(owner));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(MASS, 0);
        builder.define(COLLAPSING, 0);
    }

    public int mass() {
        return entityData.get(MASS);
    }

    public int fullness() {
        return fullness;
    }

    public boolean isCollapsing() {
        return entityData.get(COLLAPSING) > 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel serverLevel)) {
            Vec3 direction = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            Vec3 start = position().add(0.0, centerHeight(1.0F), 0.0).add(direction.scale(diameter(1.0F) / 2.0));
            level().addParticle(ParticleTypes.PORTAL, start.x, start.y, start.z, direction.x, direction.y, direction.z);
            return;
        }
        // Without its owner around it sleeps, so nothing happens that the owner can't see or stop.
        if (owner == null || !(serverLevel.getPlayerByUUID(owner) instanceof ServerPlayer player) || !player.isAlive()) {
            return;
        }
        follow(player);
        if (isCollapsing()) {
            collapse(player);
            return;
        }
        if (fullness > 0 && tickCount % TICKS_PER_DIGESTION == 0) {
            fullness--;
        }
        eatThrownItems(player);
        if (mass() >= HUNTING_MASS && fullness < CALM) {
            hunt(serverLevel);
        }
    }

    private Vec3 restingPlace(Player player) {
        double distance = 1.2 + diameter(1.0F);
        float side = player.getYRot() * Mth.DEG_TO_RAD + 0.8F;
        return player.position().add(-Mth.cos(side) * distance, 1.2 + Mth.sin(tickCount * 0.1F) * 0.1, -Mth.sin(side) * distance);
    }

    private void follow(Player player) {
        Vec3 target = restingPlace(player);
        setPos(distanceTo(player) > TELEPORT_DISTANCE ? target : position().lerp(target, 0.12));
    }

    private Vec3 center() {
        return position().add(0.0, centerHeight(1.0F), 0.0);
    }

    /** Only what the owner threw. Mined blocks, mob loot and everything dropped on death are safe. */
    private void eatThrownItems(Player player) {
        for (ItemEntity item : level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(PULL_RANGE), item -> item.getOwner() == player)) {
            if (swallow(item)) {
                item.discard();
                feed(item.getItem().getCount());
            }
        }
    }

    private void hunt(ServerLevel level) {
        level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(PULL_RANGE),
                        mob -> mob instanceof Enemy && mob.isAlive() && !mob.hasCustomName() && mob.getMaxHealth() <= mass() / 16.0F)
                .stream().min(Comparator.comparingDouble(this::distanceToSqr))
                .filter(this::swallow)
                .ifPresent(mob -> {
                    mob.discard();
                    feed((int) mob.getMaxHealth());
                });
    }

    /** Drags something closer. Returns whether it has arrived. */
    private boolean swallow(Entity food) {
        Vec3 toCenter = center().subtract(food.position().add(0.0, food.getBbHeight() / 2.0, 0.0));
        if (toCenter.length() <= diameter(1.0F) / 2.0 + 0.6) {
            return true;
        }
        food.setDeltaMovement(toCenter.normalize().scale(Math.min(0.4, toCenter.length())));
        food.needsSync = true;
        food.syncVelocity = true;
        return false;
    }

    public void feed(int amount) {
        entityData.set(MASS, Math.min(MAX_MASS, mass() + amount));
        fullness += amount;
        playSound(SoundEvents.PLAYER_BURP, 0.6F, 1.6F - mass() / (float) MAX_MASS);
        if (fullness > FULL) {
            entityData.set(COLLAPSING, COLLAPSE_TICKS);
            tellOwner("tip.avaritia.pet.collapsing");
            return;
        }
        towardsSingularity += amount;
        if (towardsSingularity >= FOOD_PER_SINGULARITY && level() instanceof ServerLevel serverLevel) {
            towardsSingularity -= FOOD_PER_SINGULARITY;
            List<Supplier<Item>> singularities = List.copyOf(Reforge.SINGULARITIES.values());
            spawnAtLocation(serverLevel, new ItemStack(singularities.get(random.nextInt(singularities.size())).get()));
            playSound(SoundEvents.PLAYER_LEVELUP, 0.6F, 1.5F);
        }
    }

    private void collapse(ServerPlayer player) {
        int left = entityData.get(COLLAPSING) - 1;
        entityData.set(COLLAPSING, left);
        if (left % 20 == 0) {
            playSound(SoundEvents.WARDEN_HEARTBEAT, 2.0F, 2.0F - left / (float) COLLAPSE_TICKS);
        }
        if (left == 0) {
            discard();
            GapingVoid.open(level(), center(), player);
        }
    }

    private void tellOwner(String message) {
        Player player = owner == null ? null : level().getPlayerByUUID(owner);
        if (player != null) {
            player.sendOverlayMessage(Component.translatable(message));
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!player.getUUID().equals(owner)) {
            return InteractionResult.PASS;
        }
        if (player.isShiftKeyDown() && !isCollapsing()) {
            ItemStack stack = new ItemStack(Reforge.PET_BLACK_HOLE.get());
            TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registryAccess());
            addAdditionalSaveData(output);
            output.discard("Owner");
            stack.set(Reforge.PET.get(), CustomData.of(output.buildResult()));
            player.setItemInHand(hand, stack);
            discard();
            return InteractionResult.CONSUME;
        }
        fullness = Math.max(0, fullness - RELIEF_PER_PAT);
        Vec3 center = center();
        ((ServerLevel) level()).sendParticles(ParticleTypes.HEART, center.x, center.y + diameter(1.0F) / 2.0, center.z, 2, 0.2, 0.1, 0.2, 0.0);
        playSound(SoundEvents.CAT_SOUNDS.get(CatSoundVariants.SoundSet.CLASSIC).adultSounds().purrSound().orElseThrow().value(), 1.0F, 1.5F);
        if (isCollapsing() && fullness <= CALM) {
            entityData.set(COLLAPSING, 0);
            tellOwner("tip.avaritia.pet.calm");
        }
        return InteractionResult.CONSUME;
    }

    /** Portals leave the pet behind, so bring it along. */
    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel oldLevel = player.level().getServer().getLevel(event.getFrom());
        for (PetBlackHole pet : oldLevel.getEntities(Reforge.PET_BLACK_HOLE_ENTITY.get(), pet -> player.getUUID().equals(pet.owner))) {
            Vec3 place = pet.restingPlace(player);
            pet.teleportTo(player.level(), place.x, place.y, place.z, Relative.ALL, 0.0F, 0.0F, false);
        }
    }

    @Override
    public float diameter(float partialTick) {
        return 0.2F + 3.0F * (float) Math.cbrt(mass() / (double) MAX_MASS);
    }

    @Override
    public float centerHeight(float partialTick) {
        return diameter(partialTick) / 2.0F;
    }

    /** It flickers faster and faster as the collapse gets closer. */
    @Override
    public float whiteness(float partialTick) {
        if (!isCollapsing()) {
            return 0.0F;
        }
        float progress = 1.0F - entityData.get(COLLAPSING) / (float) COLLAPSE_TICKS;
        return 0.35F + 0.35F * Mth.sin((tickCount + partialTick) * (0.3F + progress));
    }

    @Override
    public boolean hasEyes() {
        return true;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (MASS.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.scalable(diameter(1.0F), diameter(1.0F));
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.storeNullable("Owner", UUIDUtil.CODEC, owner);
        output.putInt("Mass", mass());
        output.putInt("Fullness", fullness);
        output.putInt("TowardsSingularity", towardsSingularity);
        output.putInt("Collapsing", entityData.get(COLLAPSING));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        input.read("Owner", UUIDUtil.CODEC).ifPresent(saved -> owner = saved);
        entityData.set(MASS, Math.clamp(input.getIntOr("Mass", 0), 0, MAX_MASS));
        fullness = input.getIntOr("Fullness", 0);
        towardsSingularity = input.getIntOr("TowardsSingularity", 0);
        entityData.set(COLLAPSING, input.getIntOr("Collapsing", 0));
    }
}
