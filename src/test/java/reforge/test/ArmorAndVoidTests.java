package reforge.test;

import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.RegistryObject;
import reforge.GapingVoid;
import reforge.InfinityArmorItem;
import reforge.PetBlackHole;
import reforge.Reforge;

@GameTestHolder(Reforge.MOD_ID)
@PrefixGameTestTemplate(false)
public class ArmorAndVoidTests {
    private static ServerPlayer survivor(GameTestHelper helper) {
        // Fake players shrug off all damage, which would hide whether the armor works.
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "tester")) {
            @Override
            public boolean isInvulnerableTo(DamageSource source) {
                return false;
            }
        };
        player.setGameMode(GameType.SURVIVAL);
        Vec3 position = helper.absoluteVec(new Vec3(8.5, 9.0, 8.5));
        player.moveTo(position.x, position.y, position.z, 0.0F, 0.0F);
        return player;
    }

    private static PetBlackHole letOut(GameTestHelper helper, ServerPlayer owner) {
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Reforge.PET_BLACK_HOLE.get()));
        owner.getMainHandItem().use(helper.getLevel(), owner, InteractionHand.MAIN_HAND);
        helper.assertTrue(owner.getMainHandItem().isEmpty(), "the item was not used up");
        return helper.getLevel().getEntitiesOfClass(PetBlackHole.class, owner.getBoundingBox().inflate(6.0)).get(0);
    }

    @GameTest(template = "empty", batch = "pet")
    public static void petEatsOnlyWhatItsOwnerThrows(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper);
        helper.getLevel().addNewPlayer(owner);
        PetBlackHole pet = letOut(helper, owner);
        ItemEntity loot = helper.spawnItem(Items.DIAMOND, 8.5F, 9.0F, 8.5F);
        loot.setNoGravity(true);
        ItemEntity junk = owner.drop(new ItemStack(Items.COBBLESTONE, 64), false, true);
        junk.setNoGravity(true);
        helper.runAfterDelay(60, () -> {
            boolean junkEaten = junk.isRemoved();
            boolean lootSafe = !loot.isRemoved();
            int mass = pet.mass();
            pet.discard();
            loot.discard();
            helper.getLevel().removePlayerImmediately(owner, Entity.RemovalReason.DISCARDED);
            helper.assertTrue(junkEaten && mass == 64, "junk was not eaten, mass " + mass);
            helper.assertTrue(lootSafe, "it ate something nobody threw");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = "petCare")
    public static void petGrowsPaysCalmsAndKeepsItsSize(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper);
        PetBlackHole pet = letOut(helper, owner);
        float smallest = pet.diameter(1.0F);
        for (int meal = 0; meal < 4; meal++) {
            pet.feed(256);
            for (int pat = 0; pat < 4; pat++) {
                pet.interact(owner, InteractionHand.MAIN_HAND);
            }
        }
        helper.assertTrue(pet.diameter(1.0F) > smallest * 5.0F && pet.getBbWidth() == pet.diameter(1.0F), "it did not grow");
        List<ItemEntity> gifts = helper.getLevel().getEntitiesOfClass(ItemEntity.class, pet.getBoundingBox().inflate(3.0));
        helper.assertTrue(gifts.size() == 1 && Reforge.SINGULARITIES.values().stream().anyMatch(item -> gifts.get(0).getItem().is(item.get())), "no singularity");
        gifts.forEach(ItemEntity::discard);

        pet.feed(PetBlackHole.FULL + 1);
        helper.assertTrue(pet.isCollapsing(), "overfeeding did nothing");
        ServerPlayer stranger = survivor(helper);
        for (int pat = 0; pat < 10; pat++) {
            pet.interact(stranger, InteractionHand.MAIN_HAND);
        }
        helper.assertTrue(pet.isCollapsing(), "a stranger could touch it");
        for (int pat = 0; pat < 5; pat++) {
            pet.interact(owner, InteractionHand.MAIN_HAND);
        }
        helper.assertFalse(pet.isCollapsing(), "petting did not calm it");

        int mass = pet.mass();
        owner.setShiftKeyDown(true);
        pet.interact(owner, InteractionHand.MAIN_HAND);
        helper.assertTrue(pet.isRemoved() && owner.getMainHandItem().is(Reforge.PET_BLACK_HOLE.get()), "could not pick it up");
        owner.getMainHandItem().use(helper.getLevel(), owner, InteractionHand.MAIN_HAND);
        PetBlackHole again = helper.getLevel().getEntitiesOfClass(PetBlackHole.class, owner.getBoundingBox().inflate(6.0)).get(0);
        helper.assertTrue(again.mass() == mass, "it lost its size");
        again.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "petCollapse", timeoutTicks = 300)
    public static void ignoredPetCollapses(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper);
        wearEverything(owner);
        helper.getLevel().addNewPlayer(owner);
        PetBlackHole pet = letOut(helper, owner);
        pet.feed(PetBlackHole.FULL + 1);
        AABB area = owner.getBoundingBox().inflate(12.0);
        helper.runAfterDelay(PetBlackHole.COLLAPSE_TICKS + 10, () -> {
            List<GapingVoid> voids = helper.getLevel().getEntitiesOfClass(GapingVoid.class, area);
            helper.getLevel().removePlayerImmediately(owner, Entity.RemovalReason.DISCARDED);
            voids.forEach(GapingVoid::discard);
            helper.assertTrue(pet.isRemoved() && voids.size() == 1, "it did not collapse");
            helper.succeed();
        });
    }

    private static void wearEverything(ServerPlayer player) {
        for (RegistryObject<Item> piece : List.of(Reforge.INFINITY_HELMET, Reforge.INFINITY_BREASTPLATE, Reforge.INFINITY_LEGGINGS, Reforge.INFINITY_BOOTS)) {
            player.setItemSlot(((ArmorItem) piece.get()).getEquipmentSlot(), new ItemStack(piece.get()));
        }
    }

    @GameTest(template = "empty")
    public static void fullSetStopsEverythingButTheSword(GameTestHelper helper) {
        ServerPlayer player = survivor(helper);
        wearEverything(player);
        helper.assertFalse(player.hurt(player.damageSources().fellOutOfWorld(), 1000.0F), "the void hurt a full set");
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        helper.assertFalse(InfinityArmorItem.hasFullSet(player), "three pieces count as a full set");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void piecesFeedCleanseAndGrantFlight(GameTestHelper helper) {
        ServerPlayer player = survivor(helper);
        wearEverything(player);
        player.getFoodData().setFoodLevel(1);
        player.setAirSupply(1);
        player.setSecondsOnFire(10);
        player.addEffect(new MobEffectInstance(MobEffects.WITHER, 200));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200));
        for (ItemStack piece : player.getArmorSlots()) {
            piece.onArmorTick(helper.getLevel(), player);
        }
        InfinityArmorItem.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        helper.assertTrue(player.getFoodData().getFoodLevel() == 20 && player.getAirSupply() == player.getMaxAirSupply(), "helmet did not feed");
        helper.assertTrue(!player.isOnFire() && !player.hasEffect(MobEffects.WITHER) && player.hasEffect(MobEffects.REGENERATION), "wrong effects removed");
        helper.assertTrue(player.getAbilities().mayfly, "no flight");
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        InfinityArmorItem.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        helper.assertFalse(player.getAbilities().mayfly, "flight stayed after taking the breastplate off");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "void", timeoutTicks = 260)
    public static void endestPearlOpensVoidThatEatsAndCollapses(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(4, 4, 4, 12, 7, 12)) {
            helper.setBlock(pos, Blocks.DIRT);
        }
        helper.setBlock(8, 7, 7, Blocks.OBSIDIAN);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(9, 8, 8));
        ServerPlayer player = survivor(helper);
        wearEverything(player);
        player.setXRot(90.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Reforge.ENDEST_PEARL.get(), 2));
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "pearl was not used up");
        AABB area = new AABB(helper.absolutePos(new BlockPos(8, 8, 8))).inflate(12.0);
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(GapingVoid.class, area).size() == 1, "no void opened");
            helper.assertBlockNotPresent(Blocks.DIRT, 8, 7, 8);
            helper.assertBlockPresent(Blocks.OBSIDIAN, 8, 7, 7);
            helper.assertTrue(pig.isDeadOrDying(), "pig survived");
        });
        helper.runAfterDelay(230, () -> {
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(GapingVoid.class, area).isEmpty(), "void never closed");
            helper.succeed();
        });
    }
}
