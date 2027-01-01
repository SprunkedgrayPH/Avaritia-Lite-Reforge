package reforge.test;

import net.minecraft.util.Prediction;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.util.ProblemReporter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import com.mojang.authlib.GameProfile;

import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.bus.api.EventPriority;
import java.util.function.Supplier;
import reforge.GapingVoid;
import reforge.InfinityArmorItem;
import reforge.PetBlackHole;
import reforge.Reforge;

public class ArmorAndVoidTests {
    private static ServerPlayer survivor(GameTestHelper helper) {
        // Fake players shrug off all damage, which would hide whether the armor works.
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "tester")) {
            @Override
            public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
                return false;
            }
        };
        player.setGameMode(GameType.SURVIVAL);
        Vec3 position = helper.absoluteVec(new Vec3(8.5, 9.0, 8.5));
        player.snapTo(position.x, position.y, position.z, 0.0F, 0.0F);
        return player;
    }

    /** As if loaded from a saved world. */
    private static GapingVoid voidOf(GameTestHelper helper, UUID owner) {
        GapingVoid gapingVoid = new GapingVoid(Reforge.GAPING_VOID.get(), helper.getLevel());
        CompoundTag saved = new CompoundTag();
        saved.store("Owner", UUIDUtil.CODEC, owner);
        gapingVoid.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        return gapingVoid;
    }

    private static void runWholeVoid(GameTestHelper helper, GapingVoid gapingVoid) {
        gapingVoid.setPos(helper.absoluteVec(new Vec3(8.5, 8.5, 8.5)));
        for (int tick = 0; tick <= GapingVoid.LIFETIME; tick++) {
            gapingVoid.tick();
        }
        helper.assertTrue(gapingVoid.isRemoved(), "void never closed");
        for (BlockPos pos : BlockPos.betweenClosed(7, 7, 7, 9, 7, 9)) {
            helper.assertBlockPresent(Blocks.DIRT, pos);
        }
    }

    @GameTest(batch = "voidProtection")
    public static void voidBreaksOnlyWhatItsOwnerMay(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(7, 7, 7, 9, 7, 9)) {
            helper.setBlock(pos, Blocks.DIRT);
        }
        ServerPlayer player = joinedPlayer(helper);
        wearEverything(player);
        UUID owner = player.getUUID();
        TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        voidOf(helper, owner).saveWithoutId(saved);
        helper.assertTrue(saved.buildResult().read("Owner", UUIDUtil.CODEC).orElseThrow().equals(owner), "owner was forgotten");
        AtomicInteger refusals = new AtomicInteger();
        Consumer<BreakBlockEvent> landClaim = event -> {
            if (event.getPlayer().getUUID().equals(owner)) {
                refusals.incrementAndGet();
                event.setCanceled(true);
            }
        };
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, BreakBlockEvent.class, landClaim);
        try {
            runWholeVoid(helper, voidOf(helper, owner));
        } finally {
            NeoForge.EVENT_BUS.unregister(landClaim);
        }
        helper.assertTrue(refusals.get() > 0, "nobody was asked");
        player.setGameMode(GameType.ADVENTURE);
        runWholeVoid(helper, voidOf(helper, owner));
        player.setGameMode(GameType.SURVIVAL);
        helper.getLevel().getServer().getPlayerList().remove(player);
        runWholeVoid(helper, voidOf(helper, owner));
        runWholeVoid(helper, new GapingVoid(Reforge.GAPING_VOID.get(), helper.getLevel()));
        helper.succeed();
    }

    private static ServerPlayer joinedPlayer(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer player = new ServerPlayer(server, helper.getLevel(), new GameProfile(UUID.randomUUID(), "joined"), ClientInformation.createDefault());
        // Minecraft's own mock player has no channel, which Forge needs.
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, CommonListenerCookie.createInitial(player.getGameProfile(), false));
        // The game spares players whose world is still loading.
        player.connection.markClientLoaded();
        player.setGameMode(GameType.SURVIVAL);
        Vec3 position = helper.absoluteVec(new Vec3(8.5, 9.0, 8.5));
        player.snapTo(position.x, position.y, position.z, 0.0F, 0.0F);
        return player;
    }

    private static float healthLostTo(GameTestHelper helper, UUID owner, ServerPlayer victim) {
        GapingVoid gapingVoid = new GapingVoid(Reforge.GAPING_VOID.get(), helper.getLevel());
        CompoundTag saved = new CompoundTag();
        saved.store("Owner", UUIDUtil.CODEC, owner);
        saved.putInt("Age", 100);
        gapingVoid.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        gapingVoid.setPos(victim.position());
        float before = victim.getHealth();
        gapingVoid.tick();
        return before - victim.getHealth();
    }

    @GameTest(batch = "voidPvp", timeoutTicks = 200)
    public static void voidFollowsPvpSetting(GameTestHelper helper) {
        // Fake players can never fight, so this needs two that really joined.
        ServerPlayer owner = joinedPlayer(helper);
        ServerPlayer other = joinedPlayer(helper);
        // Players can't be hurt for their first 60 ticks.
        helper.runAfterDelay(80, () -> {
            MinecraftServer server = helper.getLevel().getServer();
            boolean pvp = helper.getLevel().isPvpAllowed();
            float withPvpOff;
            float fromOffline;
            float withPvpOn;
            try {
                helper.getLevel().getGameRules().set(GameRules.PVP, false, server);
                withPvpOff = healthLostTo(helper, owner.getUUID(), other);
                helper.getLevel().getGameRules().set(GameRules.PVP, true, server);
                fromOffline = healthLostTo(helper, UUID.randomUUID(), other);
                withPvpOn = healthLostTo(helper, owner.getUUID(), other);
            } finally {
                helper.getLevel().getGameRules().set(GameRules.PVP, pvp, server);
                server.getPlayerList().remove(owner);
                server.getPlayerList().remove(other);
            }
            helper.assertTrue(withPvpOff == 0.0F, "hurt another player with PvP off");
            helper.assertTrue(fromOffline == 0.0F, "hurt a player for an offline owner");
            helper.assertTrue(withPvpOn > 0.0F, "did not hurt another player with PvP on");
            helper.succeed();
        });
    }

    @GameTest(batch = "advancements")
    public static void advancementsLoadAndGodsCanBleed(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        for (String name : List.of("crystal_matrix", "dire_crafting", "dire_uncrafting", "collector", "neutronium", "singularity", "catalyst", "infinity", "creative_kill")) {
            helper.assertTrue(server.getAdvancements().get(Identifier.fromNamespaceAndPath(Reforge.MOD_ID, name)) != null, name + " did not load");
        }
        ServerPlayer killer = joinedPlayer(helper);
        ServerPlayer god = joinedPlayer(helper);
        god.setGameMode(GameType.CREATIVE);
        BlockPos table = new BlockPos(8, 8, 8);
        helper.setBlock(table, Reforge.EXTREME_CRAFTING_TABLE.get());
        boolean pvp = helper.getLevel().isPvpAllowed();
        boolean spared;
        boolean killed;
        try {
            killer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Reforge.INFINITY_SWORD.get()));
            helper.getLevel().getGameRules().set(GameRules.PVP, false, server);
            killer.attack(god);
            spared = god.isAlive();
            helper.getLevel().getGameRules().set(GameRules.PVP, true, server);
            killer.attack(god);
            killed = god.isDeadOrDying();
            killer.gameMode.destroyBlock(helper.absolutePos(table));
        } finally {
            helper.getLevel().getGameRules().set(GameRules.PVP, pvp, server);
            server.getPlayerList().remove(killer);
            server.getPlayerList().remove(god);
        }
        helper.assertTrue(spared, "killed with PvP off");
        helper.assertTrue(killed, "the god lived");
        for (String name : List.of("creative_kill", "dire_uncrafting")) {
            helper.assertTrue(killer.getAdvancements().getOrStartProgress(server.getAdvancements().get(Identifier.fromNamespaceAndPath(Reforge.MOD_ID, name))).isDone(), name + " was not awarded");
        }
        helper.succeed();
    }

    @GameTest
    public static void helmetGivesNightVisionOnlyWhileWorn(GameTestHelper helper) {
        ServerPlayer player = survivor(helper);
        ItemStack helmet = new ItemStack(Reforge.INFINITY_HELMET.get());
        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        InfinityArmorItem.onPlayerTick(new PlayerTickEvent.Post(player));
        MobEffectInstance given = player.getEffect(MobEffects.NIGHT_VISION);
        helper.assertTrue(given != null && !given.endsWithin(200) && !given.isVisible(), "no steady night vision");
        for (int tick = 0; tick < 1000; tick++) {
            given.tickServer(helper.getLevel(), player, () -> { });
            InfinityArmorItem.onPlayerTick(new PlayerTickEvent.Post(player));
            given = player.getEffect(MobEffects.NIGHT_VISION);
            helper.assertFalse(given.endsWithin(200), "night vision flickers");
        }
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        InfinityArmorItem.onPlayerTick(new PlayerTickEvent.Post(player));
        helper.assertFalse(player.hasEffect(MobEffects.NIGHT_VISION), "night vision stayed without the helmet");

        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 3600));
        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        InfinityArmorItem.onPlayerTick(new PlayerTickEvent.Post(player));
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        InfinityArmorItem.onPlayerTick(new PlayerTickEvent.Post(player));
        helper.assertTrue(player.hasEffect(MobEffects.NIGHT_VISION), "the helmet took a potion's effect away");
        helper.succeed();
    }

    private static PetBlackHole letOut(GameTestHelper helper, ServerPlayer owner) {
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Reforge.PET_BLACK_HOLE.get()));
        owner.getMainHandItem().use(helper.getLevel(), owner, InteractionHand.MAIN_HAND);
        helper.assertTrue(owner.getMainHandItem().isEmpty(), "the item was not used up");
        return helper.getLevel().getEntitiesOfClass(PetBlackHole.class, owner.getBoundingBox().inflate(6.0)).get(0);
    }

    @GameTest(batch = "pet")
    public static void petEatsOnlyWhatItsOwnerThrows(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper);
        helper.getLevel().addNewPlayer(owner);
        PetBlackHole pet = letOut(helper, owner);
        ItemEntity loot = helper.spawnItem(Items.DIAMOND, 8.5F, 9.0F, 8.5F);
        loot.setNoGravity(true);
        ItemEntity junk = owner.drop(new ItemStack(Items.COBBLESTONE, 64), true, Prediction.SERVER_ONLY);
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

    @GameTest(batch = "petCare")
    public static void petGrowsPaysCalmsAndKeepsItsSize(GameTestHelper helper) {
        ServerPlayer owner = survivor(helper);
        PetBlackHole pet = letOut(helper, owner);
        float smallest = pet.diameter(1.0F);
        for (int meal = 0; meal < 4; meal++) {
            pet.feed(256);
            for (int pat = 0; pat < 4; pat++) {
                pet.interact(owner, InteractionHand.MAIN_HAND, Vec3.ZERO);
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
            pet.interact(stranger, InteractionHand.MAIN_HAND, Vec3.ZERO);
        }
        helper.assertTrue(pet.isCollapsing(), "a stranger could touch it");
        for (int pat = 0; pat < 5; pat++) {
            pet.interact(owner, InteractionHand.MAIN_HAND, Vec3.ZERO);
        }
        helper.assertFalse(pet.isCollapsing(), "petting did not calm it");

        int mass = pet.mass();
        owner.setShiftKeyDown(true);
        pet.interact(owner, InteractionHand.MAIN_HAND, Vec3.ZERO);
        helper.assertTrue(pet.isRemoved() && owner.getMainHandItem().is(Reforge.PET_BLACK_HOLE.get()), "could not pick it up");
        owner.getMainHandItem().use(helper.getLevel(), owner, InteractionHand.MAIN_HAND);
        PetBlackHole again = helper.getLevel().getEntitiesOfClass(PetBlackHole.class, owner.getBoundingBox().inflate(6.0)).get(0);
        helper.assertTrue(again.mass() == mass, "it lost its size");
        again.discard();
        helper.succeed();
    }

    @GameTest(batch = "petCollapse", timeoutTicks = 300)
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
        for (Supplier<Item> piece : List.of(Reforge.INFINITY_HELMET, Reforge.INFINITY_BREASTPLATE, Reforge.INFINITY_LEGGINGS, Reforge.INFINITY_BOOTS)) {
            player.setItemSlot(piece.get().components().get(DataComponents.EQUIPPABLE).slot(), new ItemStack(piece.get()));
        }
    }

    @GameTest
    public static void fullSetStopsEverythingButTheSword(GameTestHelper helper) {
        ServerPlayer player = survivor(helper);
        wearEverything(player);
        helper.assertFalse(player.hurtServer(helper.getLevel(), player.damageSources().fellOutOfWorld(), 1000.0F), "the void hurt a full set");
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        helper.assertFalse(InfinityArmorItem.hasFullSet(player), "three pieces count as a full set");
        helper.succeed();
    }

    @GameTest
    public static void piecesFeedCleanseAndGrantFlight(GameTestHelper helper) {
        ServerPlayer player = survivor(helper);
        wearEverything(player);
        player.getFoodData().setFoodLevel(1);
        player.setAirSupply(1);
        player.igniteForSeconds(10.0F);
        player.addEffect(new MobEffectInstance(MobEffects.WITHER, 200));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200));
        InfinityArmorItem.onPlayerTick(new PlayerTickEvent.Post(player));
        helper.assertTrue(player.getFoodData().getFoodLevel() == 20 && player.getAirSupply() == player.getMaxAirSupply(), "helmet did not feed");
        helper.assertTrue(!player.isOnFire() && !player.hasEffect(MobEffects.WITHER) && player.hasEffect(MobEffects.REGENERATION), "wrong effects removed");
        helper.assertTrue(player.getAbilities().mayfly, "no flight");
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        InfinityArmorItem.onPlayerTick(new PlayerTickEvent.Post(player));
        helper.assertFalse(player.getAbilities().mayfly, "flight stayed after taking the breastplate off");
        helper.succeed();
    }

    @GameTest(batch = "void", timeoutTicks = 260)
    public static void endestPearlOpensVoidThatEatsAndCollapses(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(4, 4, 4, 12, 7, 12)) {
            helper.setBlock(pos, Blocks.DIRT);
        }
        helper.setBlock(8, 7, 7, Blocks.OBSIDIAN);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(9, 8, 8));
        ServerPlayer player = joinedPlayer(helper);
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
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(GapingVoid.class, area).isEmpty(), "void never closed");
            helper.succeed();
        });
    }
}
