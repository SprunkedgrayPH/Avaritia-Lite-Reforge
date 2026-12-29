package entropy.test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import com.mojang.authlib.GameProfile;

import entropy.Entropy;
import entropy.Freezer;
import entropy.RedshiftArrow;
import entropy.RemnantItem;
import entropy.StillnessItem;
import entropy.UnmakerItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Entropy.MOD_ID)
@PrefixGameTestTemplate(false)
public class ToolTests {
    private static final BlockPos CENTER = new BlockPos(8, 8, 8);

    private static ServerPlayer playerHolding(GameTestHelper helper, Item item, Vec3 relativePosition) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "tester"));
        player.setGameMode(GameType.SURVIVAL);
        Vec3 position = helper.absoluteVec(relativePosition);
        player.moveTo(position.x, position.y, position.z, 0.0F, 0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        return player;
    }

    private static ServerPlayer playerHolding(GameTestHelper helper, Item item) {
        return playerHolding(helper, item, new Vec3(8.5, 9.0, 8.5));
    }

    private static void startMining(GameTestHelper helper, ServerPlayer player, BlockPos relativePos) {
        player.gameMode.handleBlockBreakAction(helper.absolutePos(relativePos),
                ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, Direction.UP, helper.getLevel().getMaxBuildHeight(), 0);
    }

    private static int amountOf(ItemStack remnant, Item item) {
        return RemnantItem.read(remnant).stream().filter(entry -> entry.stack().is(item)).mapToInt(RemnantItem.Entry::amount).sum();
    }

    @GameTest(template = "empty")
    public static void lastWordKillsThroughArmorAndTotem(GameTestHelper helper) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        zombie.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
        zombie.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        zombie.setInvulnerable(true);
        zombie.invulnerableTime = 20;
        playerHolding(helper, Entropy.LAST_WORD.get()).attack(zombie);
        helper.assertTrue(zombie.isDeadOrDying(), "zombie survived");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lastWordKillsSpawningWither(GameTestHelper helper) {
        WitherBoss wither = helper.spawnWithNoFreeWill(EntityType.WITHER, CENTER);
        wither.makeInvulnerable();
        playerHolding(helper, Entropy.LAST_WORD.get()).attack(wither);
        boolean dead = wither.isDeadOrDying();
        wither.discard();
        helper.assertTrue(dead, "wither survived");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lastWordKillsDragonThroughAnyPart(GameTestHelper helper) {
        EnderDragon dragon = helper.spawnWithNoFreeWill(EntityType.ENDER_DRAGON, CENTER);
        playerHolding(helper, Entropy.LAST_WORD.get()).attack(dragon.getSubEntities()[2]);
        boolean dying = dragon.isDeadOrDying() || dragon.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.DYING;
        dragon.discard();
        helper.assertTrue(dying, "dragon survived");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lastWordSparesOnlyCreativePlayers(GameTestHelper helper) {
        // An ordinary mock player, because fake players can never hurt other players.
        Player attacker = helper.makeMockSurvivalPlayer();
        attacker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Entropy.LAST_WORD.get()));
        Player creative = helper.makeMockPlayer();
        attacker.attack(creative);
        helper.assertFalse(creative.isDeadOrDying(), "creative player died");
        Player survival = helper.makeMockSurvivalPlayer();
        attacker.attack(survival);
        helper.assertTrue(survival.isDeadOrDying(), "survival player lived");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void unmakerMinesBedrockInSurvival(GameTestHelper helper) {
        helper.setBlock(CENTER, Blocks.BEDROCK);
        startMining(helper, playerHolding(helper, Entropy.UNMAKER.get()), CENTER);
        helper.assertBlockPresent(Blocks.AIR, CENTER);
        helper.assertItemEntityPresent(Items.BEDROCK, CENTER, 2.0);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void unmakerCannotReachFarBedrock(GameTestHelper helper) {
        BlockPos far = new BlockPos(1, 1, 1);
        helper.setBlock(far, Blocks.BEDROCK);
        startMining(helper, playerHolding(helper, Entropy.UNMAKER.get()), far);
        helper.assertBlockPresent(Blocks.BEDROCK, far);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void unmakerInstantlyMinesObsidian(GameTestHelper helper) {
        helper.setBlock(CENTER, Blocks.OBSIDIAN);
        startMining(helper, playerHolding(helper, Entropy.UNMAKER.get()), CENTER);
        helper.assertBlockPresent(Blocks.AIR, CENTER);
        helper.assertItemEntityPresent(Items.OBSIDIAN, CENTER, 2.0);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void unmakerAreaModeBundlesEverything(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-5, -5, -5), CENTER.offset(5, 5, 5))) {
            helper.setBlock(pos.immutable(), Blocks.COBBLESTONE);
        }
        BlockPos chestPos = CENTER.east();
        helper.setBlock(CENTER.below(), Blocks.BEDROCK);
        helper.setBlock(chestPos, Blocks.CHEST);
        ((ChestBlockEntity) helper.getBlockEntity(chestPos)).setItem(0, new ItemStack(Items.DIAMOND, 40));

        ServerPlayer player = playerHolding(helper, Entropy.UNMAKER.get());
        player.setShiftKeyDown(true);
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(UnmakerItem.isAreaMode(player.getMainHandItem()), "area mode did not turn on");
        startMining(helper, player, CENTER);

        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-4, -4, -4), CENTER.offset(4, 4, 4))) {
            helper.assertBlockPresent(Blocks.AIR, pos.immutable());
        }
        helper.assertBlockPresent(Blocks.COBBLESTONE, CENTER.above(5));

        List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(CENTER)).inflate(7));
        helper.assertTrue(items.size() == 1, "expected one item, found " + items.size());
        ItemStack remnant = items.get(0).getItem();
        helper.assertTrue(remnant.is(Entropy.REMNANT.get()), "drop is not a remnant");
        helper.assertTrue(amountOf(remnant, Items.COBBLESTONE) == 727, "cobblestone: " + amountOf(remnant, Items.COBBLESTONE));
        helper.assertTrue(amountOf(remnant, Items.BEDROCK) == 1, "bedrock: " + amountOf(remnant, Items.BEDROCK));
        helper.assertTrue(amountOf(remnant, Items.CHEST) == 1, "chests: " + amountOf(remnant, Items.CHEST));
        helper.assertTrue(amountOf(remnant, Items.DIAMOND) == 40, "diamonds: " + amountOf(remnant, Items.DIAMOND));
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "protected")
    public static void lastWordRespectsProtectionMods(GameTestHelper helper) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        Consumer<LivingAttackEvent> protection = event -> {
            if (event.getEntity() == zombie) {
                event.setCanceled(true);
            }
        };
        MinecraftForge.EVENT_BUS.addListener(protection);
        playerHolding(helper, Entropy.LAST_WORD.get()).attack(zombie);
        MinecraftForge.EVENT_BUS.unregister(protection);
        helper.assertFalse(zombie.isDeadOrDying(), "protected zombie died");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void remnantLeavesContainersLooseAndSplitsBigContents(GameTestHelper helper) {
        List<ItemStack> drops = new ArrayList<>(List.of(new ItemStack(Items.SHULKER_BOX), new ItemStack(Entropy.REMNANT.get())));
        for (int index = 0; index < 4; index++) {
            ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
            book.getOrCreateTag().putString("title", index + "x".repeat(20_000));
            drops.add(book);
        }
        List<ItemStack> bundled = RemnantItem.bundle(drops);
        helper.assertTrue(bundled.get(0).is(Items.SHULKER_BOX), "shulker box was packed");
        helper.assertTrue(RemnantItem.read(bundled.get(1)).isEmpty(), "remnant was packed");
        List<ItemStack> remnants = bundled.subList(2, bundled.size());
        helper.assertTrue(remnants.size() > 1, "big contents were not split");
        helper.assertTrue(remnants.stream().mapToInt(remnant -> amountOf(remnant, Items.WRITTEN_BOOK)).sum() == 4, "books were lost");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void remnantLosesNothingInCreative(GameTestHelper helper) {
        ItemStack remnant = RemnantItem.bundle(List.of(new ItemStack(Items.DIRT, 64), new ItemStack(Items.DIRT, 64))).get(0);
        ServerPlayer player = playerHolding(helper, Items.AIR);
        player.setGameMode(GameType.CREATIVE);
        for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
            player.getInventory().items.set(slot, new ItemStack(Items.STONE, 64));
        }
        player.getInventory().items.set(20, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.MAIN_HAND, remnant);
        remnant.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getInventory().countItem(Items.DIRT) == 64, "inventory has " + player.getInventory().countItem(Items.DIRT));
        helper.assertTrue(amountOf(remnant, Items.DIRT) == 64, "remnant has " + amountOf(remnant, Items.DIRT));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void remnantKeepsWhatDoesNotFit(GameTestHelper helper) {
        ItemStack remnant = RemnantItem.bundle(List.of(new ItemStack(Items.DIRT, 64), new ItemStack(Items.DIRT, 64), new ItemStack(Items.DIRT, 64))).get(0);
        ServerPlayer player = playerHolding(helper, Items.AIR);
        for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
            player.getInventory().items.set(slot, new ItemStack(Items.STONE, 64));
        }
        player.getInventory().items.set(20, ItemStack.EMPTY);
        player.getInventory().items.set(21, new ItemStack(Items.DIRT, 60));
        player.setItemInHand(InteractionHand.MAIN_HAND, remnant);
        remnant.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        int inInventory = player.getInventory().countItem(Items.DIRT);
        helper.assertTrue(inInventory == 128, "inventory has " + inInventory);
        helper.assertTrue(amountOf(remnant, Items.DIRT) == 124, "remnant has " + amountOf(remnant, Items.DIRT));
        helper.succeed();
    }

    private static float redshiftDamage(GameTestHelper helper, int distance, int row) {
        IronGolem target = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(row, 8, 1 + distance));
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
        target.setHealth(1000.0F);
        ServerPlayer player = playerHolding(helper, Entropy.REDSHIFT.get(), new Vec3(row + 0.5, 8.0, 1.5));
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        List<RedshiftArrow> arrows = helper.getLevel().getEntitiesOfClass(RedshiftArrow.class, player.getBoundingBox().inflate(2));
        helper.assertTrue(arrows.size() == 1, "expected one arrow, found " + arrows.size());
        RedshiftArrow arrow = arrows.get(0);
        double launchSpeed = arrow.getDeltaMovement().length();
        arrow.tick();
        helper.assertTrue(arrow.getDeltaMovement().length() > launchSpeed, "arrow did not speed up");
        for (int tick = 0; tick < 40 && !arrow.isRemoved(); tick++) {
            arrow.tick();
        }
        float damage = 1000.0F - target.getHealth();
        target.discard();
        return damage;
    }

    @GameTest(template = "empty", batch = "redshift")
    public static void redshiftDamageGrowsWithDistance(GameTestHelper helper) {
        float near = redshiftDamage(helper, 5, 3);
        float far = redshiftDamage(helper, 14, 13);
        helper.assertTrue(near >= 20.0F, "near damage was " + near);
        helper.assertTrue(far >= near + 30.0F, "near " + near + ", far " + far);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "stillness", timeoutTicks = 260)
    public static void stillnessFreezesThenReleases(GameTestHelper helper) {
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, CENTER);
        Arrow arrow = helper.spawn(EntityType.ARROW, new BlockPos(4, 12, 4));
        arrow.setDeltaMovement(0.0, 0.0, 0.5);
        Vec3 zombiePosition = zombie.position();
        Vec3 arrowPosition = arrow.position();
        ServerPlayer player = playerHolding(helper, Entropy.STILLNESS.get());
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        helper.runAfterDelay(StillnessItem.FREEZE_TICKS - 5, () -> {
            helper.assertTrue(zombie.position().equals(zombiePosition), "zombie moved while frozen");
            helper.assertTrue(arrow.position().equals(arrowPosition), "arrow moved while frozen");
        });
        helper.runAfterDelay(StillnessItem.FREEZE_TICKS + 5, () -> {
            helper.assertFalse(Freezer.isFrozen(zombie) || Freezer.isFrozen(arrow), "still frozen");
            helper.assertTrue(zombie.getY() < zombiePosition.y, "zombie did not start falling again");
            helper.assertTrue(arrow.getZ() > arrowPosition.z, "arrow did not carry on");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = "stillness_kill")
    public static void frozenMobsCanBeHitRepeatedlyAndDie(GameTestHelper helper) {
        LivingEntity zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        ServerPlayer player = playerHolding(helper, Entropy.STILLNESS.get());
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.runAfterDelay(2, () -> zombie.hurt(helper.getLevel().damageSources().playerAttack(player), 5.0F));
        helper.runAfterDelay(4, () -> {
            float health = zombie.getHealth();
            zombie.hurt(helper.getLevel().damageSources().playerAttack(player), 5.0F);
            helper.assertTrue(zombie.getHealth() < health, "second hit did nothing");
            zombie.hurt(helper.getLevel().damageSources().genericKill(), 1000.0F);
        });
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(zombie.isRemoved(), "dead zombie is stuck in the world");
            helper.succeed();
        });
    }
}
