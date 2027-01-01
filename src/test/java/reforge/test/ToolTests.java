package reforge.test;

import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.util.ProblemReporter;
import java.util.Optional;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.CraftingInput;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import com.mojang.authlib.GameProfile;

import reforge.InfinityPickaxeItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.BonemealEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.bus.api.EventPriority;
import reforge.ExtremeTableBlockEntity;
import reforge.ExtremeTableMenu;
import reforge.AreaMode;
import reforge.HeavenArrow;
import reforge.InfinityBowItem;
import reforge.MatterClusterItem;
import reforge.Reforge;

public class ToolTests {
    private static final BlockPos CENTER = new BlockPos(8, 8, 8);

    private static ServerPlayer playerHolding(GameTestHelper helper, Item item, Vec3 relativePosition) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "tester"));
        player.setGameMode(GameType.SURVIVAL);
        Vec3 position = helper.absoluteVec(relativePosition);
        player.snapTo(position.x, position.y, position.z, 0.0F, 0.0F);
        // A new player looks in a random direction, and the bow shoots where the head points.
        player.setYHeadRot(0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        return player;
    }

    private static ServerPlayer playerHolding(GameTestHelper helper, Item item) {
        return playerHolding(helper, item, new Vec3(8.5, 9.0, 8.5));
    }

    private static void startMining(GameTestHelper helper, ServerPlayer player, BlockPos relativePos) {
        player.gameMode.handleBlockBreakAction(helper.absolutePos(relativePos),
                ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, Direction.UP, helper.getLevel().getMaxY(), 0);
    }

    private static int amountOf(ItemStack cluster, Item item) {
        return MatterClusterItem.read(cluster).stream().filter(entry -> entry.stack().is(item)).mapToInt(MatterClusterItem.Entry::amount).sum();
    }

    @GameTest
    public static void infinitySwordKillsThroughArmorAndTotem(GameTestHelper helper) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, CENTER);
        zombie.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
        zombie.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        zombie.setPermanentlyInvulnerable(true);
        zombie.setInvulnerableTime(20);
        playerHolding(helper, Reforge.INFINITY_SWORD.get()).attack(zombie);
        helper.assertTrue(zombie.isDeadOrDying(), "zombie survived");
        helper.succeed();
    }

    @GameTest
    public static void infinitySwordKillsSpawningWither(GameTestHelper helper) {
        WitherBoss wither = helper.spawnWithNoFreeWill(EntityTypes.WITHER, CENTER);
        wither.makeInvulnerable();
        playerHolding(helper, Reforge.INFINITY_SWORD.get()).attack(wither);
        boolean dead = wither.isDeadOrDying();
        wither.discard();
        helper.assertTrue(dead, "wither survived");
        helper.succeed();
    }

    @GameTest
    public static void infinitySwordKillsDragonThroughAnyPart(GameTestHelper helper) {
        EnderDragon dragon = helper.spawnWithNoFreeWill(EntityTypes.ENDER_DRAGON, CENTER);
        playerHolding(helper, Reforge.INFINITY_SWORD.get()).attack(dragon.getSubEntities()[2]);
        boolean dying = dragon.isDeadOrDying() || dragon.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.DYING;
        dragon.discard();
        helper.assertTrue(dying, "dragon survived");
        helper.succeed();
    }

    @GameTest
    public static void infinitySwordKillsEvenCreativePlayers(GameTestHelper helper) {
        // An ordinary mock player, because fake players can never hurt other players.
        Player attacker = helper.makeMockPlayer(GameType.SURVIVAL);
        attacker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Reforge.INFINITY_SWORD.get()));
        for (Player victim : List.of(helper.makeMockPlayer(GameType.CREATIVE), helper.makeMockPlayer(GameType.SURVIVAL))) {
            attacker.attack(victim);
            helper.assertTrue(victim.isDeadOrDying(), (victim.isCreative() ? "creative" : "survival") + " player lived");
        }
        helper.succeed();
    }

    @GameTest
    public static void infinitySwordBarelyHurtsInfinityArmorAndIsBlocked(GameTestHelper helper) {
        Player attacker = helper.makeMockPlayer(GameType.SURVIVAL);
        attacker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Reforge.INFINITY_SWORD.get()));
        Player armored = helper.makeMockPlayer(GameType.SURVIVAL);
        armored.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Reforge.INFINITY_HELMET.get()));
        armored.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Reforge.INFINITY_BREASTPLATE.get()));
        armored.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Reforge.INFINITY_LEGGINGS.get()));
        armored.setItemSlot(EquipmentSlot.FEET, new ItemStack(Reforge.INFINITY_BOOTS.get()));
        attacker.attack(armored);
        helper.assertTrue(armored.getHealth() == armored.getMaxHealth() - 4.0F, "armored player has " + armored.getHealth());

        Player blocking = helper.makeMockPlayer(GameType.SURVIVAL);
        blocking.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Reforge.INFINITY_SWORD.get()));
        blocking.getMainHandItem().use(helper.getLevel(), blocking, InteractionHand.MAIN_HAND);
        attacker.attack(blocking);
        blocking.hurtServer(helper.getLevel(), helper.getLevel().damageSources().lava(), 5.0F);
        helper.assertTrue(blocking.getHealth() == blocking.getMaxHealth(), "the block let something through");
        blocking.stopUsingItem();
        attacker.attack(blocking);
        helper.assertTrue(blocking.isDeadOrDying(), "still blocked after letting go");
        helper.succeed();
    }

    @GameTest
    public static void infinityPickaxeMinesBedrockInSurvival(GameTestHelper helper) {
        helper.setBlock(CENTER, Blocks.BEDROCK);
        startMining(helper, playerHolding(helper, Reforge.INFINITY_PICKAXE.get()), CENTER);
        helper.assertBlockPresent(Blocks.AIR, CENTER);
        helper.assertItemEntityPresent(Items.BEDROCK, CENTER, 2.0);
        helper.succeed();
    }

    @GameTest
    public static void infinityPickaxeCannotReachFarBedrock(GameTestHelper helper) {
        BlockPos far = new BlockPos(1, 1, 1);
        helper.setBlock(far, Blocks.BEDROCK);
        startMining(helper, playerHolding(helper, Reforge.INFINITY_PICKAXE.get()), far);
        helper.assertBlockPresent(Blocks.BEDROCK, far);
        helper.succeed();
    }

    @GameTest
    public static void infinityPickaxeInstantlyMinesObsidian(GameTestHelper helper) {
        helper.setBlock(CENTER, Blocks.OBSIDIAN);
        startMining(helper, playerHolding(helper, Reforge.INFINITY_PICKAXE.get()), CENTER);
        helper.assertBlockPresent(Blocks.AIR, CENTER);
        helper.assertItemEntityPresent(Items.OBSIDIAN, CENTER, 2.0);
        helper.succeed();
    }

    private static Holder<Enchantment> fortune(GameTestHelper helper) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE);
    }

    private static void switchMode(GameTestHelper helper, ServerPlayer player) {
        player.setShiftKeyDown(true);
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        player.setShiftKeyDown(false);
        helper.assertTrue(AreaMode.isOn(player.getMainHandItem()), "area mode did not turn on");
    }

    private static List<ItemEntity> itemsAround(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(CENTER)).inflate(7));
    }

    @GameTest
    public static void infinityPickaxeAreaModeBundlesEverythingButWood(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-5, -5, -5), CENTER.offset(5, 5, 5))) {
            helper.setBlock(pos.immutable(), Blocks.COBBLESTONE);
        }
        BlockPos hopperPos = CENTER.east();
        helper.setBlock(CENTER.below(), Blocks.BEDROCK);
        helper.setBlock(CENTER.west(), Blocks.CHEST);
        helper.setBlock(hopperPos, Blocks.HOPPER);
        helper.getBlockEntity(hopperPos, HopperBlockEntity.class).setItem(0, new ItemStack(Items.DIAMOND, 40));
        BlockPos tooFar = CENTER.east(8);
        helper.setBlock(tooFar, Blocks.COBBLESTONE);

        ServerPlayer player = playerHolding(helper, Reforge.INFINITY_PICKAXE.get());
        player.setXRot(90.0F);
        switchMode(helper, player);
        player.gameMode.destroyBlock(helper.absolutePos(CENTER));

        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-5, -5, -5), CENTER.offset(5, 5, 5))) {
            helper.assertBlockPresent(pos.equals(CENTER.west()) ? Blocks.CHEST : Blocks.AIR, pos.immutable());
        }
        helper.assertBlockPresent(Blocks.COBBLESTONE, tooFar);

        List<ItemEntity> items = itemsAround(helper);
        helper.assertTrue(items.size() == 1, "expected one item, found " + items.size());
        ItemStack cluster = items.get(0).getItem();
        helper.assertTrue(cluster.is(Reforge.MATTER_CLUSTER.get()), "drop is not a cluster");
        helper.assertTrue(amountOf(cluster, Items.COBBLESTONE) == 1328, "cobblestone: " + amountOf(cluster, Items.COBBLESTONE));
        helper.assertTrue(amountOf(cluster, Items.BEDROCK) == 1, "bedrock: " + amountOf(cluster, Items.BEDROCK));
        helper.assertTrue(amountOf(cluster, Items.DIAMOND) == 40, "diamonds: " + amountOf(cluster, Items.DIAMOND));
        helper.succeed();
    }

    @GameTest
    public static void infinityPickaxeTunnelsThroughWalls(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-2, -4, -1), CENTER.offset(2, 5, 1))) {
            helper.setBlock(pos.immutable(), Blocks.COBBLESTONE);
        }
        ServerPlayer player = playerHolding(helper, Reforge.INFINITY_PICKAXE.get(), new Vec3(8.5, 8.0, 4.5));
        switchMode(helper, player);
        player.gameMode.destroyBlock(helper.absolutePos(CENTER));
        helper.assertBlockPresent(Blocks.AIR, CENTER.above(5));
        helper.assertBlockPresent(Blocks.AIR, CENTER.below());
        helper.assertBlockPresent(Blocks.COBBLESTONE, CENTER.below(2));
        helper.succeed();
    }

    /** Our extra luck is only for the World Breaker, and a wrong loot file would silently give it to every tool. */
    @GameTest
    public static void otherPickaxesAreNotLucky(GameTestHelper helper) {
        helper.setBlock(CENTER, Blocks.DIAMOND_ORE);
        ServerPlayer player = playerHolding(helper, Items.DIAMOND_PICKAXE);
        player.gameMode.destroyBlock(helper.absolutePos(CENTER));
        int diamonds = itemsAround(helper).stream().map(ItemEntity::getItem).filter(stack -> stack.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(diamonds == 1, "diamonds: " + diamonds);
        helper.succeed();
    }

    @GameTest
    public static void infinityPickaxeIsLuckyAndHammers(GameTestHelper helper) {
        helper.setBlock(CENTER, Blocks.DIAMOND_ORE);
        ServerPlayer player = playerHolding(helper, Items.AIR);
        player.setItemInHand(InteractionHand.MAIN_HAND, InfinityPickaxeItem.lucky(helper.getLevel().registryAccess()));
        helper.assertTrue(player.getMainHandItem().getEnchantmentLevel(fortune(helper)) == 10, "no Fortune X");
        player.gameMode.destroyBlock(helper.absolutePos(CENTER));
        int diamonds = itemsAround(helper).stream().map(ItemEntity::getItem).filter(stack -> stack.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(diamonds >= 4 && diamonds % 4 == 0, "diamonds: " + diamonds);

        switchMode(helper, player);
        IronGolem golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, CENTER);
        player.getMainHandItem().hurtEnemy(golem, player);
        helper.assertTrue(golem.getDeltaMovement().y >= 2.0, "golem was not launched");
        golem.discard();
        helper.succeed();
    }

    @GameTest
    public static void pickedUpClustersMerge(GameTestHelper helper) {
        ServerPlayer player = playerHolding(helper, Items.AIR);
        player.getInventory().getNonEquipmentItems().set(5, MatterClusterItem.bundle(List.of(new ItemStack(Items.DIRT, 64), new ItemStack(Items.STICK, 3)), helper.getLevel().registryAccess()).get(0));
        ItemEntity dropped = helper.spawnItem(Items.STONE, 8.5F, 9.0F, 8.5F);
        dropped.setItem(MatterClusterItem.bundle(List.of(new ItemStack(Items.DIRT, 64), new ItemStack(Items.DIAMOND, 2)), helper.getLevel().registryAccess()).get(0));
        dropped.setNoPickUpDelay();
        dropped.playerTouch(player);
        ItemStack carried = player.getInventory().getNonEquipmentItems().get(5);
        helper.assertTrue(dropped.isRemoved(), "the cluster stayed on the ground");
        helper.assertTrue(player.getInventory().countItem(Reforge.MATTER_CLUSTER.get()) == 1, "the clusters did not merge");
        helper.assertTrue(amountOf(carried, Items.DIRT) == 128 && amountOf(carried, Items.STICK) == 3 && amountOf(carried, Items.DIAMOND) == 2, "items were lost");

        List<ItemStack> lots = Collections.nCopies(63, new ItemStack(Items.DIRT, 64));
        ItemStack donor = MatterClusterItem.bundle(lots, helper.getLevel().registryAccess()).get(0);
        helper.assertFalse(MatterClusterItem.pour(donor, carried, helper.getLevel().registryAccess()), "a cluster was overfilled");
        helper.assertTrue(MatterClusterItem.countItems(carried) == MatterClusterItem.FULL_LOOK
                && MatterClusterItem.countItems(donor) == 63 * 64 + 133 - MatterClusterItem.FULL_LOOK, "a full cluster lost items");
        helper.succeed();
    }

    @GameTest(batch = "protected")
    public static void infinitySwordRespectsProtectionMods(GameTestHelper helper) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, CENTER);
        Consumer<LivingIncomingDamageEvent> protection = event -> {
            if (event.getEntity() == zombie) {
                event.setCanceled(true);
            }
        };
        NeoForge.EVENT_BUS.addListener(protection);
        playerHolding(helper, Reforge.INFINITY_SWORD.get()).attack(zombie);
        NeoForge.EVENT_BUS.unregister(protection);
        helper.assertFalse(zombie.isDeadOrDying(), "protected zombie died");
        helper.succeed();
    }

    @GameTest
    public static void clusterLeavesContainersLooseAndSplitsBigContents(GameTestHelper helper) {
        List<ItemStack> drops = new ArrayList<>(List.of(new ItemStack(Items.SHULKER_BOX), new ItemStack(Reforge.MATTER_CLUSTER.get())));
        for (int index = 0; index < 4; index++) {
            ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
            book.set(DataComponents.CUSTOM_NAME, Component.literal(index + "x".repeat(20_000)));
            drops.add(book);
        }
        List<ItemStack> bundled = MatterClusterItem.bundle(drops, helper.getLevel().registryAccess());
        helper.assertTrue(bundled.get(0).is(Items.SHULKER_BOX), "shulker box was packed");
        helper.assertTrue(MatterClusterItem.read(bundled.get(1)).isEmpty(), "cluster was packed");
        List<ItemStack> clusters = bundled.subList(2, bundled.size());
        helper.assertTrue(clusters.size() > 1, "big contents were not split");
        helper.assertTrue(clusters.stream().mapToInt(cluster -> amountOf(cluster, Items.WRITTEN_BOOK)).sum() == 4, "books were lost");
        helper.succeed();
    }

    @GameTest
    public static void clusterLosesNothingInCreative(GameTestHelper helper) {
        ItemStack cluster = MatterClusterItem.bundle(List.of(new ItemStack(Items.DIRT, 64), new ItemStack(Items.DIRT, 64)), helper.getLevel().registryAccess()).get(0);
        ServerPlayer player = playerHolding(helper, Items.AIR);
        player.setGameMode(GameType.CREATIVE);
        for (int slot = 0; slot < player.getInventory().getNonEquipmentItems().size(); slot++) {
            player.getInventory().getNonEquipmentItems().set(slot, new ItemStack(Items.STONE, 64));
        }
        player.getInventory().getNonEquipmentItems().set(20, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.MAIN_HAND, cluster);
        cluster.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getInventory().countItem(Items.DIRT) == 64, "inventory has " + player.getInventory().countItem(Items.DIRT));
        helper.assertTrue(amountOf(cluster, Items.DIRT) == 64, "cluster has " + amountOf(cluster, Items.DIRT));
        helper.succeed();
    }

    @GameTest
    public static void clusterKeepsWhatDoesNotFit(GameTestHelper helper) {
        ItemStack cluster = MatterClusterItem.bundle(List.of(new ItemStack(Items.DIRT, 64), new ItemStack(Items.DIRT, 64), new ItemStack(Items.DIRT, 64)), helper.getLevel().registryAccess()).get(0);
        ServerPlayer player = playerHolding(helper, Items.AIR);
        for (int slot = 0; slot < player.getInventory().getNonEquipmentItems().size(); slot++) {
            player.getInventory().getNonEquipmentItems().set(slot, new ItemStack(Items.STONE, 64));
        }
        player.getInventory().getNonEquipmentItems().set(20, ItemStack.EMPTY);
        player.getInventory().getNonEquipmentItems().set(21, new ItemStack(Items.DIRT, 60));
        player.setItemInHand(InteractionHand.MAIN_HAND, cluster);
        cluster.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        int inInventory = player.getInventory().countItem(Items.DIRT);
        helper.assertTrue(inInventory == 128, "inventory has " + inInventory);
        helper.assertTrue(amountOf(cluster, Items.DIRT) == 124, "cluster has " + amountOf(cluster, Items.DIRT));
        helper.succeed();
    }

    @GameTest(batch = "infinityBow")
    public static void infinityBowFiresOnceDrawnAndRainsArrows(GameTestHelper helper) {
        ServerPlayer player = playerHolding(helper, Reforge.INFINITY_BOW.get(), new Vec3(8.5, 8.0, 1.5));
        ItemStack bow = player.getMainHandItem();
        bow.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.isUsingItem() && player.getUseItemRemainingTicks() == InfinityBowItem.DRAW_TICKS, "bow is not being drawn");
        AABB area = new AABB(helper.absolutePos(CENTER)).inflate(40.0);

        IronGolem target = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(8, 8, 6));
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
        target.setHealth(1000.0F);
        bow.finishUsingItem(helper.getLevel(), player);
        List<HeavenArrow> shot = helper.getLevel().getEntitiesOfClass(HeavenArrow.class, area);
        helper.assertTrue(shot.size() == 5, "fired " + shot.size() + " arrows");
        double[] sideways = shot.stream().mapToDouble(arrow -> arrow.getDeltaMovement().x).sorted().toArray();
        for (int index = 1; index < sideways.length; index++) {
            // 0.26 apart, give or take 0.1 of random spread.
            helper.assertTrue(sideways[index] - sideways[index - 1] > 0.1, "the arrows do not fan out");
        }
        for (HeavenArrow arrow : shot) {
            for (int tick = 0; tick < 10 && !arrow.isRemoved(); tick++) {
                arrow.tick();
            }
        }
        helper.assertTrue(target.getHealth() <= 850.0F, "golem still has " + target.getHealth());
        target.discard();
        helper.getLevel().getEntitiesOfClass(HeavenArrow.class, area).forEach(HeavenArrow::discard);

        for (BlockPos pos : BlockPos.betweenClosed(6, 7, 1, 10, 7, 6)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        player.setXRot(60.0F);
        bow.finishUsingItem(helper.getLevel(), player);
        for (HeavenArrow arrow : helper.getLevel().getEntitiesOfClass(HeavenArrow.class, area)) {
            for (int tick = 0; tick < 10; tick++) {
                arrow.tick();
            }
        }
        List<HeavenArrow> barrage = helper.getLevel().getEntitiesOfClass(HeavenArrow.class, area, HeavenArrow::isPartOfBarrage);
        helper.assertTrue(barrage.size() == 5 * HeavenArrow.BARRAGE_SIZE, "barrage had " + barrage.size());
        helper.getLevel().getEntitiesOfClass(HeavenArrow.class, area).forEach(HeavenArrow::discard);
        helper.succeed();
    }

    @GameTest
    public static void shovelDigsAreaOnlyInItsSecondMode(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(6, 6, 6, 10, 8, 10)) {
            helper.setBlock(pos, Blocks.DIRT);
        }
        ServerPlayer player = playerHolding(helper, Reforge.INFINITY_SHOVEL.get());
        player.gameMode.destroyBlock(helper.absolutePos(CENTER));
        helper.assertBlockPresent(Blocks.DIRT, 7, 8, 8);
        itemsAround(helper).forEach(ItemEntity::discard);
        BlockPos ore = new BlockPos(9, 7, 9);
        BlockPos bedrock = new BlockPos(9, 7, 8);
        helper.setBlock(ore, Blocks.DIAMOND_ORE);
        helper.setBlock(bedrock, Blocks.BEDROCK);
        helper.setBlock(9, 7, 7, Blocks.STONE);
        helper.setBlock(8, 7, 7, Blocks.CLAY);
        player.setXRot(90.0F);
        switchMode(helper, player);
        player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(7, 8, 8)));
        helper.assertBlockNotPresent(Blocks.DIRT, 6, 6, 6);
        helper.assertBlockPresent(Blocks.AIR, 9, 7, 7);
        helper.assertBlockPresent(Blocks.DIAMOND_ORE, ore);
        helper.assertBlockPresent(Blocks.BEDROCK, bedrock);
        List<ItemEntity> items = itemsAround(helper);
        helper.assertTrue(items.size() == 1 && MatterClusterItem.countItems(items.get(0).getItem()) == 4
                && amountOf(items.get(0).getItem(), Items.CLAY_BALL) == 4, "it did not throw exactly the trash away");
        helper.succeed();
    }

    @GameTest
    public static void axeFellsWholeTree(GameTestHelper helper) {
        for (int height = 0; height < 6; height++) {
            helper.setBlock(CENTER.above(height), Blocks.OAK_LOG);
        }
        BlockPos leaf = CENTER.above(6);
        helper.setBlock(leaf, Blocks.OAK_LEAVES);
        helper.setBlock(CENTER.east(3), Blocks.OAK_LOG);
        startMining(helper, playerHolding(helper, Reforge.INFINITY_AXE.get(), new Vec3(6.5, 8.0, 8.5)), CENTER);
        helper.assertBlockPresent(Blocks.AIR, CENTER.above(5));
        helper.assertBlockPresent(Blocks.AIR, leaf);
        helper.assertBlockPresent(Blocks.OAK_LOG, CENTER.east(3));
        helper.succeed();
    }

    /** Reaches past its own arena, so it runs alone. */
    @GameTest(batch = "axeClears")
    public static void axeClearsAllWoodAndPlantsAround(GameTestHelper helper) {
        helper.setBlock(CENTER, Blocks.GRASS_BLOCK);
        helper.setBlock(CENTER.above(), Blocks.POPPY);
        helper.setBlock(CENTER.east(6), Blocks.OAK_PLANKS);
        helper.setBlock(CENTER.west(6), Blocks.BIRCH_LEAVES);
        helper.setBlock(CENTER.north(6), Blocks.STONE);
        ServerPlayer player = playerHolding(helper, Reforge.INFINITY_AXE.get());
        player.setShiftKeyDown(true);
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertBlockPresent(Blocks.DIRT, CENTER);
        helper.assertBlockPresent(Blocks.AIR, CENTER.above());
        helper.assertBlockPresent(Blocks.AIR, CENTER.east(6));
        helper.assertBlockPresent(Blocks.AIR, CENTER.west(6));
        helper.assertBlockPresent(Blocks.STONE, CENTER.north(6));
        helper.succeed();
    }

    @GameTest
    public static void hoeTillsAndGrowsField(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-4, 0, -4), CENTER.offset(4, 0, 4))) {
            helper.setBlock(pos.immutable(), Blocks.DIRT);
        }
        ServerPlayer player = playerHolding(helper, Reforge.INFINITY_HOE.get());
        BlockPos corner = CENTER.offset(4, 0, 4);
        useOn(helper, player, CENTER);
        helper.assertBlockPresent(Blocks.FARMLAND, corner);
        helper.setBlock(corner.above(), Blocks.WHEAT);
        player.setShiftKeyDown(true);
        useOn(helper, player, CENTER);
        helper.assertTrue(helper.getBlockState(corner.above()).getValue(CropBlock.AGE) > 0, "wheat did not grow");
        helper.succeed();
    }

    private static void useOn(GameTestHelper helper, ServerPlayer player, BlockPos relativePos) {
        BlockPos pos = helper.absolutePos(relativePos);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
    }

    @GameTest
    public static void skullfireSwordBeheadsSkeletons(GameTestHelper helper) {
        Skeleton skeleton = helper.spawnWithNoFreeWill(EntityTypes.SKELETON, CENTER);
        // Fake players don't tick, so they always hit at minimum strength.
        skeleton.setHealth(0.01F);
        ServerPlayer player = playerHolding(helper, Reforge.SKULLFIRE_SWORD.get());
        player.attack(skeleton);
        helper.assertTrue(skeleton.isDeadOrDying(), "skeleton survived");
        helper.assertItemEntityPresent(Items.WITHER_SKELETON_SKULL, CENTER, 3.0);
        helper.succeed();
    }

    @GameTest
    public static void endestPearlsStackTo64(GameTestHelper helper) {
        ServerPlayer player = playerHolding(helper, Items.AIR);
        for (int count = 0; count < 64; count++) {
            player.getInventory().add(new ItemStack(Reforge.ENDEST_PEARL.get()));
        }
        helper.assertTrue(player.getInventory().getNonEquipmentItems().stream().anyMatch(stack -> stack.is(Reforge.ENDEST_PEARL.get()) && stack.getCount() == 64), "64 pearls did not make one stack");
        helper.succeed();
    }

    /** Lays every one of our 9x9 recipes out on a real table and takes the result. */
    @GameTest
    public static void extremeTableCraftsEveryRecipe(GameTestHelper helper) {
        helper.setBlock(CENTER, Reforge.EXTREME_CRAFTING_TABLE.get());
        ExtremeTableBlockEntity table = helper.getBlockEntity(CENTER, ExtremeTableBlockEntity.class);
        ServerPlayer player = playerHolding(helper, Items.AIR);
        int crafted = 0;
        for (RecipeHolder<CraftingRecipe> recipe : helper.getLevel().recipeAccess().recipeMap().byType(RecipeType.CRAFTING)) {
            if (!recipe.id().identifier().getNamespace().equals(Reforge.MOD_ID) || !(recipe.value() instanceof ShapedRecipe shaped)) {
                continue;
            }
            player.getInventory().clearContent();
            ExtremeTableMenu menu = (ExtremeTableMenu) table.createMenu(1, player.getInventory(), player);
            for (int index = 0; index < shaped.getIngredients().size(); index++) {
                Optional<Ingredient> ingredient = shaped.getIngredients().get(index);
                if (ingredient.isPresent()) {
                    int slot = 1 + index % shaped.getWidth() + index / shaped.getWidth() * ExtremeTableMenu.GRID_SIZE;
                    menu.getSlot(slot).set(new ItemStack(ingredient.get().items().findFirst().orElseThrow()));
                }
            }
            ItemStack expected = shaped.assemble(CraftingInput.EMPTY);
            helper.assertTrue(menu.getSlot(0).getItem().is(expected.getItem()), recipe.id() + " gave " + menu.getSlot(0).getItem());
            menu.quickMoveStack(player, 0);
            helper.assertTrue(player.getInventory().countItem(expected.getItem()) == expected.getCount(), recipe.id() + " was not collected");
            if (expected.is(Reforge.INFINITY_PICKAXE.get())) {
                helper.assertTrue(player.getInventory().getNonEquipmentItems().stream().anyMatch(stack -> stack.getEnchantmentLevel(fortune(helper)) == 10), "crafted without Fortune X");
            }
            for (int slot = 1; slot <= 81; slot++) {
                helper.assertFalse(menu.getSlot(slot).hasItem(), recipe.id() + " left ingredients behind");
            }
            crafted++;
        }
        helper.assertTrue(crafted >= 21, "only " + crafted + " recipes loaded");
        helper.succeed();
    }

    @GameTest
    public static void extremeTableKeepsAndDropsItems(GameTestHelper helper) {
        helper.setBlock(CENTER, Reforge.EXTREME_CRAFTING_TABLE.get());
        ExtremeTableBlockEntity table = helper.getBlockEntity(CENTER, ExtremeTableBlockEntity.class);
        ServerPlayer player = playerHolding(helper, Items.AIR);
        ((ExtremeTableMenu) table.createMenu(1, player.getInventory(), player)).getSlot(81).set(new ItemStack(Items.DIAMOND, 7));
        ExtremeTableBlockEntity reloaded = new ExtremeTableBlockEntity(table.getBlockPos(), table.getBlockState());
        reloaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(),
                table.saveWithoutMetadata(helper.getLevel().registryAccess())));
        ExtremeTableMenu reopened = (ExtremeTableMenu) reloaded.createMenu(1, player.getInventory(), player);
        helper.assertTrue(reopened.getSlot(81).getItem().getCount() == 7, "items were lost on save");
        helper.setBlock(CENTER, Blocks.AIR);
        helper.assertItemEntityPresent(Items.DIAMOND, CENTER, 2.0);
        helper.succeed();
    }

    /** A land-claim mod protects one block of the field and one plant. */
    @GameTest
    public static void hoeRespectsProtectedBlocks(GameTestHelper helper) {
        BlockPos claimed = CENTER.east(2);
        BlockPos claimedPlant = CENTER.west(2).above();
        for (BlockPos pos : List.of(CENTER, claimed, claimedPlant.below())) {
            helper.setBlock(pos, Blocks.DIRT);
        }
        Consumer<PlayerInteractEvent.RightClickBlock> denyClick = event -> event.setCanceled(event.getPos().equals(helper.absolutePos(claimed)));
        Consumer<BonemealEvent> denyGrowth = event -> event.setCanceled(event.getPos().equals(helper.absolutePos(claimedPlant)));
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, PlayerInteractEvent.RightClickBlock.class, denyClick);
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, BonemealEvent.class, denyGrowth);
        try {
            ServerPlayer player = playerHolding(helper, Reforge.INFINITY_HOE.get());
            useOn(helper, player, CENTER);
            helper.assertBlockPresent(Blocks.FARMLAND, CENTER);
            helper.assertBlockPresent(Blocks.DIRT, claimed);
            helper.setBlock(CENTER.above(), Blocks.WHEAT);
            helper.setBlock(claimedPlant, Blocks.WHEAT);
            player.setShiftKeyDown(true);
            useOn(helper, player, CENTER);
            helper.assertTrue(helper.getBlockState(CENTER.above()).getValue(CropBlock.AGE) > 0, "wheat did not grow");
            helper.assertTrue(helper.getBlockState(claimedPlant).getValue(CropBlock.AGE) == 0, "protected wheat grew");
        } finally {
            NeoForge.EVENT_BUS.unregister(denyClick);
            NeoForge.EVENT_BUS.unregister(denyGrowth);
        }
        helper.succeed();
    }

    @GameTest
    public static void reopenedTableRespectsLimitedCrafting(GameTestHelper helper) {
        helper.setBlock(CENTER, Reforge.EXTREME_CRAFTING_TABLE.get());
        ExtremeTableBlockEntity table = helper.getBlockEntity(CENTER, ExtremeTableBlockEntity.class);
        ServerPlayer player = playerHolding(helper, Items.AIR);
        ((ExtremeTableMenu) table.createMenu(1, player.getInventory(), player)).getSlot(1).set(new ItemStack(Reforge.NEUTRONIUM_BLOCK.get()));
        helper.assertTrue(((ExtremeTableMenu) table.createMenu(1, player.getInventory(), player)).getSlot(0).hasItem(), "result missing after reopening");
        helper.getLevel().getGameRules().set(GameRules.LIMITED_CRAFTING, true, helper.getLevel().getServer());
        try {
            helper.assertFalse(((ExtremeTableMenu) table.createMenu(1, player.getInventory(), player)).getSlot(0).hasItem(), "gave a locked recipe");
        } finally {
            helper.getLevel().getGameRules().set(GameRules.LIMITED_CRAFTING, false, helper.getLevel().getServer());
        }
        helper.succeed();
    }
}
