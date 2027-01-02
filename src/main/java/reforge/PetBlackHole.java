package reforge;

import java.util.ArrayList;
import net.minecraft.util.text.TranslationTextComponent;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.particles.ParticleTypes;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.network.IPacket;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.DamageSource;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntitySize;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.Pose;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.network.NetworkHooks;
import net.minecraftforge.fml.RegistryObject;

/** A black hole that follows its owner, grows on what the owner throws to it, and collapses if overfed and not calmed. */
@Mod.EventBusSubscriber(modid = Reforge.MOD_ID)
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

    private static final DataParameter<Integer> MASS = EntityDataManager.defineId(PetBlackHole.class, DataSerializers.INT);
    private static final DataParameter<Integer> COLLAPSING = EntityDataManager.defineId(PetBlackHole.class, DataSerializers.INT);

    @Nullable private UUID owner;
    private int fullness;
    private int towardsSingularity;

    public PetBlackHole(EntityType<? extends PetBlackHole> type, World level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public PetBlackHole(ServerPlayerEntity owner) {
        this(Reforge.PET_BLACK_HOLE_ENTITY.get(), owner.level);
        this.owner = owner.getUUID();
        moveTo(restingPlace(owner));
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(MASS, 0);
        entityData.define(COLLAPSING, 0);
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
        if (!(level instanceof ServerWorld)) {
            Vector3d direction = new Vector3d(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            Vector3d start = position().add(0.0, centerHeight(1.0F), 0.0).add(direction.scale(diameter(1.0F) / 2.0));
            level.addParticle(ParticleTypes.PORTAL, start.x, start.y, start.z, direction.x, direction.y, direction.z);
            return;
        }
        ServerWorld serverLevel = (ServerWorld) level;
        // Without its owner around it sleeps, so nothing happens that the owner can't see or stop.
        if (owner == null || !(serverLevel.getPlayerByUUID(owner) instanceof ServerPlayerEntity) || !((ServerPlayerEntity) serverLevel.getPlayerByUUID(owner)).isAlive()) {
            return;
        }
        ServerPlayerEntity player = (ServerPlayerEntity) serverLevel.getPlayerByUUID(owner);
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

    private Vector3d restingPlace(PlayerEntity player) {
        double distance = 1.2 + diameter(1.0F);
        float side = player.yRot * (float) (Math.PI / 180.0) + 0.8F;
        return player.position().add(-MathHelper.cos(side) * distance, 1.2 + MathHelper.sin(tickCount * 0.1F) * 0.1, -MathHelper.sin(side) * distance);
    }

    private void follow(PlayerEntity player) {
        Vector3d target = restingPlace(player);
        Vector3d next = distanceTo(player) > TELEPORT_DISTANCE ? target : position().add(target.subtract(position()).scale(0.12));
        setPos(next.x, next.y, next.z);
    }

    private Vector3d center() {
        return position().add(0.0, centerHeight(1.0F), 0.0);
    }

    /** Only what the owner threw. Mined blocks, mob loot and everything dropped on death are safe. */
    private void eatThrownItems(PlayerEntity player) {
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(PULL_RANGE), item -> item.isAlive() && player.getUUID().equals(item.getThrower()))) {
            if (swallow(item)) {
                item.remove();
                feed(item.getItem().getCount());
            }
        }
    }

    private void hunt(ServerWorld level) {
        level.getEntitiesOfClass(MobEntity.class, getBoundingBox().inflate(PULL_RANGE),
                        mob -> mob instanceof IMob && mob.isAlive() && !mob.hasCustomName() && mob.getMaxHealth() <= mass() / 16.0F)
                .stream().min(Comparator.comparingDouble(this::distanceToSqr))
                .filter(this::swallow)
                .ifPresent(mob -> {
                    mob.remove();
                    feed((int) mob.getMaxHealth());
                });
    }

    /** Drags something closer. Returns whether it has arrived. */
    private boolean swallow(Entity food) {
        Vector3d toCenter = center().subtract(food.position().add(0.0, food.getBbHeight() / 2.0, 0.0));
        if (toCenter.length() <= diameter(1.0F) / 2.0 + 0.6) {
            return true;
        }
        food.setDeltaMovement(toCenter.normalize().scale(Math.min(0.4, toCenter.length())));
        food.hasImpulse = true;
        food.hurtMarked = true;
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
        if (towardsSingularity >= FOOD_PER_SINGULARITY) {
            towardsSingularity -= FOOD_PER_SINGULARITY;
            List<RegistryObject<Item>> singularities = new ArrayList<>(Reforge.SINGULARITIES.values());
            spawnAtLocation(new ItemStack(singularities.get(random.nextInt(singularities.size())).get()));
            playSound(SoundEvents.PLAYER_LEVELUP, 0.6F, 1.5F);
        }
    }

    private void collapse(ServerPlayerEntity player) {
        int left = entityData.get(COLLAPSING) - 1;
        entityData.set(COLLAPSING, left);
        if (left % 20 == 0) {
            playSound(SoundEvents.NOTE_BLOCK_BASEDRUM, 2.0F, 2.0F - left / (float) COLLAPSE_TICKS);
        }
        if (left == 0) {
            remove();
            GapingVoid.open(level, center(), player);
        }
    }

    private void tellOwner(String message) {
        PlayerEntity player = owner == null ? null : level.getPlayerByUUID(owner);
        if (player != null) {
            player.displayClientMessage(new TranslationTextComponent(message), true);
        }
    }

    @Override
    public ActionResultType interact(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND || !player.getMainHandItem().isEmpty()) {
            return ActionResultType.PASS;
        }
        if (level.isClientSide) {
            return ActionResultType.SUCCESS;
        }
        if (!player.getUUID().equals(owner)) {
            return ActionResultType.PASS;
        }
        if (player.isShiftKeyDown() && !isCollapsing()) {
            ItemStack stack = new ItemStack(Reforge.PET_BLACK_HOLE.get());
            CompoundNBT tag = new CompoundNBT();
            addAdditionalSaveData(tag);
            tag.remove("Owner");
            stack.addTagElement(PetBlackHoleItem.PET, tag);
            player.setItemInHand(hand, stack);
            remove();
            return ActionResultType.CONSUME;
        }
        fullness = Math.max(0, fullness - RELIEF_PER_PAT);
        Vector3d center = center();
        ((ServerWorld) level).sendParticles(ParticleTypes.HEART, center.x, center.y + diameter(1.0F) / 2.0, center.z, 2, 0.2, 0.1, 0.2, 0.0);
        playSound(SoundEvents.CAT_PURR, 1.0F, 1.5F);
        if (isCollapsing() && fullness <= CALM) {
            entityData.set(COLLAPSING, 0);
            tellOwner("tip.avaritia.pet.calm");
        }
        return ActionResultType.CONSUME;
    }

    /** Portals leave the pet behind, so bring it along. */
    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayerEntity)) {
            return;
        }
        ServerPlayerEntity player = (ServerPlayerEntity) event.getEntity();
        ServerWorld oldLevel = player.server.getLevel(event.getFrom());
        for (Entity entity : oldLevel.getEntities(Reforge.PET_BLACK_HOLE_ENTITY.get(), pet -> player.getUUID().equals(((PetBlackHole) pet).owner))) {
            PetBlackHole pet = (PetBlackHole) entity;
            Vector3d place = pet.restingPlace(player);
            PetBlackHole moved = Reforge.PET_BLACK_HOLE_ENTITY.get().create(player.getLevel());
            moved.restoreFrom(pet);
            moved.moveTo(place);
            pet.remove(false);
            player.getLevel().addFromAnotherDimension(moved);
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
        return 0.35F + 0.35F * MathHelper.sin((tickCount + partialTick) * (0.3F + progress));
    }

    @Override
    public boolean hasEyes() {
        return true;
    }

    @Override
    public void onSyncedDataUpdated(DataParameter<?> key) {
        super.onSyncedDataUpdated(key);
        if (MASS.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    public EntitySize getDimensions(Pose pose) {
        return EntitySize.scalable(diameter(1.0F), diameter(1.0F));
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(CompoundNBT tag) {
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
        tag.putInt("Mass", mass());
        tag.putInt("Fullness", fullness);
        tag.putInt("TowardsSingularity", towardsSingularity);
        tag.putInt("Collapsing", entityData.get(COLLAPSING));
    }

    @Override
    protected void readAdditionalSaveData(CompoundNBT tag) {
        if (tag.hasUUID("Owner")) {
            owner = tag.getUUID("Owner");
        }
        entityData.set(MASS, MathHelper.clamp(tag.getInt("Mass"), 0, MAX_MASS));
        fullness = tag.getInt("Fullness");
        towardsSingularity = tag.getInt("TowardsSingularity");
        entityData.set(COLLAPSING, tag.getInt("Collapsing"));
    }

    @Override
    public IPacket<?> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
