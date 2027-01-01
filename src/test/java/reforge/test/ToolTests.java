package reforge.test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import com.mojang.authlib.GameProfile;

import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.BonemealEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import reforge.ExtremeTableBlockEntity;
import reforge.ExtremeTableMenu;
import reforge.AreaMode;
import reforge.HeavenArrow;
import reforge.InfinityBowItem;
import reforge.MatterClusterItem;
import reforge.Reforge;

@GameTestHolder(Reforge.MOD_ID)
@PrefixGameTestTemplate(false)
public class ToolTests {
    private static final BlockPos CENTER = new BlockPos(8, 8, 8);

    private static ServerPlayer playerHolding(GameTestHelper helper, Item item, Vec3 relativePosition) {
        StandIn player = new StandIn(helper.getLevel(), new GameProfile(UUID.randomUUID(), "tester"));
        player.setGameMode(GameType.SURVIVAL);
        Vec3 position = helper.absoluteVec(relativePosition);
        player.moveTo(position.x, position.y, position.z, 0.0F, 0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        return player;
    }

    private static ServerPlayer playerHolding(GameTestHelper helper, Item item) {
        return playerHolding(helper, item, new Vec3(8.5, 9.0, 8.5));
    }

    private static Player survivalPlayer(GameTestHelper helper) {
        return new Player(helper.getLevel(), BlockPos.ZERO, 0.0F, new GameProfile(UUID.randomUUID(), "survivor")) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }
        };
    }

    private static void startMining(GameTestHelper helper, ServerPlayer player, BlockPos relativePos) {
        player.gameMode.handleBlockBreakAction(helper.absolutePos(relativePos),
                ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, Direction.UP, helper.getLevel().getMaxBuildHeight());
    }

    private static int amountOf(ItemStack cluster, Item item) {
        return MatterClusterItem.read(cluster).stream().filter(entry -> entry.stack().is(item)).mapToInt(MatterClusterItem.Entry::amount).sum();
    }

    @GameTest(template = "empty")
    public static void infinitySwordKillsThroughArmorAndTotem(GameTestHelper helper) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        zombie.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
        zombie.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        zombie.setInvulnerable(true);
        zombie.invulnerableTime = 20;
        playerHolding(helper, Reforge.INFINITY_SWORD.get()).attack(zombie);
        Check.that(zombie.isDeadOrDying(), "zombie survived");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void infinitySwordKillsSpawningWither(GameTestHelper helper) {
        WitherBoss wither = helper.spawnWithNoFreeWill(EntityType.WITHER, CENTER);
        wither.makeInvulnerable();
        playerHolding(helper, Reforge.INFINITY_SWORD.get()).attack(wither);
        boolean dead = wither.isDeadOrDying();
        wither.discard();
        Check.that(dead, "wither survived");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void infinitySwordKillsDragonThroughAnyPart(GameTestHelper helper) {
        EnderDragon dragon = helper.spawnWithNoFreeWill(EntityType.ENDER_DRAGON, CENTER);
        playerHolding(helper, Reforge.INFINITY_SWORD.get()).attack(dragon.getSubEntities()[2]);
        boolean dying = dragon.isDeadOrDying() || dragon.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.DYING;
        dragon.discard();
        Check.that(dying, "dragon survived");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void infinitySwordKillsEvenCreativePlayers(GameTestHelper helper) {
        // An ordinary mock player, because fake players can never hurt other players.
        Player attacker = survivalPlayer(helper);
        attacker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Reforge.INFINITY_SWORD.get()));
        for (Player victim : List.of(helper.makeMockPlayer(), survivalPlayer(helper))) {
            attacker.attack(victim);
            Check.that(victim.isDeadOrDying(), (victim.isCreative() ? "creative" : "survival") + " player lived");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void infinitySwordBarelyHurtsInfinityArmorAndIsBlocked(GameTestHelper helper) {
        Player attacker = survivalPlayer(helper);
        attacker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Reforge.INFINITY_SWORD.get()));
        Player armored = survivalPlayer(helper);
        armored.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Reforge.INFINITY_HELMET.get()));
        armored.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Reforge.INFINITY_BREASTPLATE.get()));
        armored.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Reforge.INFINITY_LEGGINGS.get()));
        armored.setItemSlot(EquipmentSlot.FEET, new ItemStack(Reforge.INFINITY_BOOTS.get()));
        attacker.attack(armored);
        Check.that(armored.getHealth() == armored.getMaxHealth() - 4.0F, "armored player has " + armored.getHealth());

        Player blocking = survivalPlayer(helper);
        blocking.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Reforge.INFINITY_SWORD.get()));
        blocking.getMainHandItem().use(helper.getLevel(), blocking, InteractionHand.MAIN_HAND);
        attacker.attack(blocking);
        blocking.hurt(DamageSource.LAVA, 5.0F);
        Check.that(blocking.getHealth() == blocking.getMaxHealth(), "the block let something through");
        blocking.stopUsingItem();
        attacker.attack(blocking);
        Check.that(blocking.isDeadOrDying(), "still blocked after letting go");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void infinityPickaxeMinesBedrockInSurvival(GameTestHelper helper) {
        helper.setBlock(CENTER, Blocks.BEDROCK);
        startMining(helper, playerHolding(helper, Reforge.INFINITY_PICKAXE.get()), CENTER);
        helper.assertBlockPresent(Blocks.AIR, CENTER);
        helper.assertItemEntityPresent(Items.BEDROCK, CENTER, 2.0);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void infinityPickaxeCannotReachFarBedrock(GameTestHelper helper) {
        BlockPos far = new BlockPos(1, 1, 1);
        helper.setBlock(far, Blocks.BEDROCK);
        startMining(helper, playerHolding(helper, Reforge.INFINITY_PICKAXE.get()), far);
        helper.assertBlockPresent(Blocks.BEDROCK, far);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void infinityPickaxeInstantlyMinesObsidian(GameTestHelper helper) {
        helper.setBlock(CENTER, Blocks.OBSIDIAN);
        startMining(helper, playerHolding(helper, Reforge.INFINITY_PICKAXE.get()), CENTER);
        helper.assertBlockPresent(Blocks.AIR, CENTER);
        helper.assertItemEntityPresent(Items.OBSIDIAN, CENTER, 2.0);
        helper.succeed();
    }

    private static void switchMode(GameTestHelper helper, ServerPlayer player) {
        player.setShiftKeyDown(true);
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        player.setShiftKeyDown(false);
        Check.that(AreaMode.isOn(player.getMainHandItem()), "area mode did not turn on");
    }

    private static List<ItemEntity> itemsAround(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(CENTER)).inflate(7));
    }

    @GameTest(template = "empty")
    public static void infinityPickaxeAreaModeBundlesEverythingButWood(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-5, -5, -5), CENTER.offset(5, 5, 5))) {
            helper.setBlock(pos.immutable(), Blocks.COBBLESTONE);
        }
        BlockPos hopperPos = CENTER.east();
        helper.setBlock(CENTER.below(), Blocks.BEDROCK);
        helper.setBlock(CENTER.west(), Blocks.CHEST);
        helper.setBlock(hopperPos, Blocks.HOPPER);
        ((HopperBlockEntity) helper.getBlockEntity(hopperPos)).setItem(0, new ItemStack(Items.DIAMOND, 40));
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
        Check.that(items.size() == 1, "expected one item, found " + items.size());
        ItemStack cluster = items.get(0).getItem();
        Check.that(cluster.is(Reforge.MATTER_CLUSTER.get()), "drop is not a cluster");
        Check.that(amountOf(cluster, Items.COBBLESTONE) == 1328, "cobblestone: " + amountOf(cluster, Items.COBBLESTONE));
        Check.that(amountOf(cluster, Items.BEDROCK) == 1, "bedrock: " + amountOf(cluster, Items.BEDROCK));
        Check.that(amountOf(cluster, Items.DIAMOND) == 40, "diamonds: " + amountOf(cluster, Items.DIAMOND));
        helper.succeed();
    }

    @GameTest(template = "empty")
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

    @GameTest(template = "empty")
    public static void infinityPickaxeIsLuckyAndHammers(GameTestHelper helper) {
        helper.setBlock(CENTER, Blocks.DIAMOND_ORE);
        ServerPlayer player = playerHolding(helper, Items.AIR);
        player.setItemInHand(InteractionHand.MAIN_HAND, Reforge.INFINITY_PICKAXE.get().getDefaultInstance());
        Check.that(EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, player.getMainHandItem()) == 10, "no Fortune X");
        player.gameMode.destroyBlock(helper.absolutePos(CENTER));
        int diamonds = itemsAround(helper).stream().map(ItemEntity::getItem).filter(stack -> stack.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum();
        Check.that(diamonds >= 4 && diamonds % 4 == 0, "diamonds: " + diamonds);

        switchMode(helper, player);
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, CENTER);
        player.getMainHandItem().hurtEnemy(golem, player);
        Check.that(golem.getDeltaMovement().y >= 2.0, "golem was not launched");
        golem.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pickedUpClustersMerge(GameTestHelper helper) {
        ServerPlayer player = playerHolding(helper, Items.AIR);
        player.getInventory().items.set(5, MatterClusterItem.bundle(List.of(new ItemStack(Items.DIRT, 64), new ItemStack(Items.STICK, 3))).get(0));
        ItemEntity dropped = helper.spawnItem(Items.STONE, 8.5F, 9.0F, 8.5F);
        dropped.setItem(MatterClusterItem.bundle(List.of(new ItemStack(Items.DIRT, 64), new ItemStack(Items.DIAMOND, 2))).get(0));
        dropped.setNoPickUpDelay();
        dropped.playerTouch(player);
        ItemStack carried = player.getInventory().items.get(5);
        Check.that(dropped.isRemoved(), "the cluster stayed on the ground");
        Check.that(player.getInventory().countItem(Reforge.MATTER_CLUSTER.get()) == 1, "the clusters did not merge");
        Check.that(amountOf(carried, Items.DIRT) == 128 && amountOf(carried, Items.STICK) == 3 && amountOf(carried, Items.DIAMOND) == 2, "items were lost");

        List<ItemStack> lots = Collections.nCopies(63, new ItemStack(Items.DIRT, 64));
        ItemStack donor = MatterClusterItem.bundle(lots).get(0);
        Check.that(!(MatterClusterItem.pour(donor, carried)), "a cluster was overfilled");
        Check.that(MatterClusterItem.countItems(carried) == MatterClusterItem.FULL_LOOK
                && MatterClusterItem.countItems(donor) == 63 * 64 + 133 - MatterClusterItem.FULL_LOOK, "a full cluster lost items");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "protected")
    public static void infinitySwordRespectsProtectionMods(GameTestHelper helper) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        Consumer<LivingAttackEvent> protection = event -> {
            if (event.getEntity() == zombie) {
                event.setCanceled(true);
            }
        };
        MinecraftForge.EVENT_BUS.addListener(protection);
        playerHolding(helper, Reforge.INFINITY_SWORD.get()).attack(zombie);
        MinecraftForge.EVENT_BUS.unregister(protection);
        Check.that(!(zombie.isDeadOrDying()), "protected zombie died");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void clusterLeavesContainersLooseAndSplitsBigContents(GameTestHelper helper) {
        List<ItemStack> drops = new ArrayList<>(List.of(new ItemStack(Items.SHULKER_BOX), new ItemStack(Reforge.MATTER_CLUSTER.get())));
        for (int index = 0; index < 4; index++) {
            ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
            book.getOrCreateTag().putString("title", index + "x".repeat(20_000));
            drops.add(book);
        }
        List<ItemStack> bundled = MatterClusterItem.bundle(drops);
        Check.that(bundled.get(0).is(Items.SHULKER_BOX), "shulker box was packed");
        Check.that(MatterClusterItem.read(bundled.get(1)).isEmpty(), "cluster was packed");
        List<ItemStack> clusters = bundled.subList(2, bundled.size());
        Check.that(clusters.size() > 1, "big contents were not split");
        Check.that(clusters.stream().mapToInt(cluster -> amountOf(cluster, Items.WRITTEN_BOOK)).sum() == 4, "books were lost");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void clusterLosesNothingInCreative(GameTestHelper helper) {
        ItemStack cluster = MatterClusterItem.bundle(List.of(new ItemStack(Items.DIRT, 64), new ItemStack(Items.DIRT, 64))).get(0);
        ServerPlayer player = playerHolding(helper, Items.AIR);
        player.setGameMode(GameType.CREATIVE);
        for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
            player.getInventory().items.set(slot, new ItemStack(Items.STONE, 64));
        }
        player.getInventory().items.set(20, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.MAIN_HAND, cluster);
        cluster.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        Check.that(player.getInventory().countItem(Items.DIRT) == 64, "inventory has " + player.getInventory().countItem(Items.DIRT));
        Check.that(amountOf(cluster, Items.DIRT) == 64, "cluster has " + amountOf(cluster, Items.DIRT));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void clusterKeepsWhatDoesNotFit(GameTestHelper helper) {
        ItemStack cluster = MatterClusterItem.bundle(List.of(new ItemStack(Items.DIRT, 64), new ItemStack(Items.DIRT, 64), new ItemStack(Items.DIRT, 64))).get(0);
        ServerPlayer player = playerHolding(helper, Items.AIR);
        for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
            player.getInventory().items.set(slot, new ItemStack(Items.STONE, 64));
        }
        player.getInventory().items.set(20, ItemStack.EMPTY);
        player.getInventory().items.set(21, new ItemStack(Items.DIRT, 60));
        player.setItemInHand(InteractionHand.MAIN_HAND, cluster);
        cluster.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        int inInventory = player.getInventory().countItem(Items.DIRT);
        Check.that(inInventory == 128, "inventory has " + inInventory);
        Check.that(amountOf(cluster, Items.DIRT) == 124, "cluster has " + amountOf(cluster, Items.DIRT));
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "infinityBow")
    public static void infinityBowFiresOnceDrawnAndRainsArrows(GameTestHelper helper) {
        ServerPlayer player = playerHolding(helper, Reforge.INFINITY_BOW.get(), new Vec3(8.5, 8.0, 1.5));
        ItemStack bow = player.getMainHandItem();
        bow.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        Check.that(player.isUsingItem() && player.getUseItemRemainingTicks() == InfinityBowItem.DRAW_TICKS, "bow is not being drawn");
        AABB area = new AABB(helper.absolutePos(CENTER)).inflate(40.0);

        IronGolem target = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(8, 8, 6));
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
        target.setHealth(1000.0F);
        bow.finishUsingItem(helper.getLevel(), player);
        List<HeavenArrow> shot = helper.getLevel().getEntitiesOfClass(HeavenArrow.class, area);
        Check.that(shot.size() == 5, "fired " + shot.size() + " arrows");
        double[] sideways = shot.stream().mapToDouble(arrow -> arrow.getDeltaMovement().x).sorted().toArray();
        for (int index = 1; index < sideways.length; index++) {
            // 0.26 apart, give or take 0.1 of random spread.
            Check.that(sideways[index] - sideways[index - 1] > 0.1, "the arrows do not fan out");
        }
        for (HeavenArrow arrow : shot) {
            for (int tick = 0; tick < 10 && !arrow.isRemoved(); tick++) {
                arrow.tick();
            }
        }
        Check.that(target.getHealth() <= 850.0F, "golem still has " + target.getHealth());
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
        Check.that(barrage.size() == 5 * HeavenArrow.BARRAGE_SIZE, "barrage had " + barrage.size());
        helper.getLevel().getEntitiesOfClass(HeavenArrow.class, area).forEach(HeavenArrow::discard);
        helper.succeed();
    }

    @GameTest(template = "empty")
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
        Check.that(items.size() == 1 && MatterClusterItem.countItems(items.get(0).getItem()) == 4
                && amountOf(items.get(0).getItem(), Items.CLAY_BALL) == 4, "it did not throw exactly the trash away");
        helper.succeed();
    }

    @GameTest(template = "empty")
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
    @GameTest(template = "empty", batch = "axeClears")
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

    @GameTest(template = "empty")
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
        Check.that(helper.getBlockState(corner.above()).getValue(CropBlock.AGE) > 0, "wheat did not grow");
        helper.succeed();
    }

    private static void useOn(GameTestHelper helper, ServerPlayer player, BlockPos relativePos) {
        BlockPos pos = helper.absolutePos(relativePos);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
    }

    @GameTest(template = "empty")
    public static void skullfireSwordBeheadsSkeletons(GameTestHelper helper) {
        Skeleton skeleton = helper.spawnWithNoFreeWill(EntityType.SKELETON, CENTER);
        // Fake players don't tick, so they always hit at minimum strength.
        skeleton.setHealth(0.01F);
        ServerPlayer player = playerHolding(helper, Reforge.SKULLFIRE_SWORD.get());
        player.attack(skeleton);
        Check.that(skeleton.isDeadOrDying(), "skeleton survived");
        helper.assertItemEntityPresent(Items.WITHER_SKELETON_SKULL, CENTER, 3.0);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void endestPearlsStackTo64(GameTestHelper helper) {
        ServerPlayer player = playerHolding(helper, Items.AIR);
        for (int count = 0; count < 64; count++) {
            player.getInventory().add(new ItemStack(Reforge.ENDEST_PEARL.get()));
        }
        Check.that(player.getInventory().items.stream().anyMatch(stack -> stack.is(Reforge.ENDEST_PEARL.get()) && stack.getCount() == 64), "64 pearls did not make one stack");
        helper.succeed();
    }

    /** Lays every one of our 9x9 recipes out on a real table and takes the result. */
    @GameTest(template = "empty")
    public static void extremeTableCraftsEveryRecipe(GameTestHelper helper) {
        helper.setBlock(CENTER, Reforge.EXTREME_CRAFTING_TABLE.get());
        ExtremeTableBlockEntity table = (ExtremeTableBlockEntity) helper.getBlockEntity(CENTER);
        ServerPlayer player = playerHolding(helper, Items.AIR);
        int crafted = 0;
        for (CraftingRecipe recipe : helper.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            if (!recipe.getId().getNamespace().equals(Reforge.MOD_ID) || !(recipe instanceof ShapedRecipe shaped)) {
                continue;
            }
            player.getInventory().clearContent();
            ExtremeTableMenu menu = (ExtremeTableMenu) table.createMenu(1, player.getInventory(), player);
            for (int index = 0; index < shaped.getIngredients().size(); index++) {
                ItemStack[] options = shaped.getIngredients().get(index).getItems();
                if (options.length > 0) {
                    int slot = 1 + index % shaped.getWidth() + index / shaped.getWidth() * ExtremeTableMenu.GRID_SIZE;
                    menu.getSlot(slot).set(ItemHandlerHelper.copyStackWithSize(options[0], 1));
                }
            }
            ItemStack expected = shaped.getResultItem();
            Check.that(menu.getSlot(0).getItem().is(expected.getItem()), recipe.getId() + " gave " + menu.getSlot(0).getItem());
            menu.quickMoveStack(player, 0);
            Check.that(player.getInventory().countItem(expected.getItem()) == expected.getCount(), recipe.getId() + " was not collected");
            if (expected.is(Reforge.INFINITY_PICKAXE.get())) {
                Check.that(player.getInventory().items.stream().anyMatch(stack -> EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, stack) == 10), "crafted without Fortune X");
            }
            for (int slot = 1; slot <= 81; slot++) {
                Check.that(!(menu.getSlot(slot).hasItem()), recipe.getId() + " left ingredients behind");
            }
            crafted++;
        }
        Check.that(crafted >= 21, "only " + crafted + " recipes loaded");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void extremeTableKeepsAndDropsItems(GameTestHelper helper) {
        helper.setBlock(CENTER, Reforge.EXTREME_CRAFTING_TABLE.get());
        ExtremeTableBlockEntity table = (ExtremeTableBlockEntity) helper.getBlockEntity(CENTER);
        ServerPlayer player = playerHolding(helper, Items.AIR);
        ((ExtremeTableMenu) table.createMenu(1, player.getInventory(), player)).getSlot(81).set(new ItemStack(Items.DIAMOND, 7));
        ExtremeTableBlockEntity reloaded = new ExtremeTableBlockEntity(table.getBlockPos(), table.getBlockState());
        reloaded.load(table.saveWithoutMetadata());
        ExtremeTableMenu reopened = (ExtremeTableMenu) reloaded.createMenu(1, player.getInventory(), player);
        Check.that(reopened.getSlot(81).getItem().getCount() == 7, "items were lost on save");
        helper.setBlock(CENTER, Blocks.AIR);
        helper.assertItemEntityPresent(Items.DIAMOND, CENTER, 2.0);
        helper.succeed();
    }

    /** A land-claim mod protects one block of the field and one plant. */
    @GameTest(template = "empty")
    public static void hoeRespectsProtectedBlocks(GameTestHelper helper) {
        BlockPos claimed = CENTER.east(2);
        BlockPos claimedPlant = CENTER.west(2).above();
        for (BlockPos pos : List.of(CENTER, claimed, claimedPlant.below())) {
            helper.setBlock(pos, Blocks.DIRT);
        }
        Consumer<PlayerInteractEvent.RightClickBlock> denyClick = event -> event.setCanceled(event.getPos().equals(helper.absolutePos(claimed)));
        Consumer<BonemealEvent> denyGrowth = event -> event.setCanceled(event.getPos().equals(helper.absolutePos(claimedPlant)));
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, PlayerInteractEvent.RightClickBlock.class, denyClick);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, BonemealEvent.class, denyGrowth);
        try {
            ServerPlayer player = playerHolding(helper, Reforge.INFINITY_HOE.get());
            useOn(helper, player, CENTER);
            helper.assertBlockPresent(Blocks.FARMLAND, CENTER);
            helper.assertBlockPresent(Blocks.DIRT, claimed);
            helper.setBlock(CENTER.above(), Blocks.WHEAT);
            helper.setBlock(claimedPlant, Blocks.WHEAT);
            player.setShiftKeyDown(true);
            useOn(helper, player, CENTER);
            Check.that(helper.getBlockState(CENTER.above()).getValue(CropBlock.AGE) > 0, "wheat did not grow");
            Check.that(helper.getBlockState(claimedPlant).getValue(CropBlock.AGE) == 0, "protected wheat grew");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(denyClick);
            MinecraftForge.EVENT_BUS.unregister(denyGrowth);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void reopenedTableRespectsLimitedCrafting(GameTestHelper helper) {
        helper.setBlock(CENTER, Reforge.EXTREME_CRAFTING_TABLE.get());
        ExtremeTableBlockEntity table = (ExtremeTableBlockEntity) helper.getBlockEntity(CENTER);
        ServerPlayer player = playerHolding(helper, Items.AIR);
        ((ExtremeTableMenu) table.createMenu(1, player.getInventory(), player)).getSlot(1).set(new ItemStack(Reforge.NEUTRONIUM_BLOCK.get()));
        Check.that(((ExtremeTableMenu) table.createMenu(1, player.getInventory(), player)).getSlot(0).hasItem(), "result missing after reopening");
        GameRules.BooleanValue limited = helper.getLevel().getGameRules().getRule(GameRules.RULE_LIMITED_CRAFTING);
        limited.set(true, helper.getLevel().getServer());
        try {
            Check.that(!(((ExtremeTableMenu) table.createMenu(1, player.getInventory(), player)).getSlot(0).hasItem()), "gave a locked recipe");
        } finally {
            limited.set(false, helper.getLevel().getServer());
        }
        helper.succeed();
    }
}
