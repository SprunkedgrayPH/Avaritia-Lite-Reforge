package reforge.test;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import com.mojang.authlib.GameProfile;

import io.netty.channel.embedded.EmbeddedChannel;
import java.io.File;
import java.lang.reflect.Field;
import io.netty.util.AttributeKey;
import net.minecraftforge.fml.network.FMLNetworkConstants;
import net.minecraft.server.management.PlayerProfileCache;
import net.minecraft.util.math.BlockPos;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.PacketDirection;
import net.minecraft.util.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.PlayerInteractionManager;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.DamageSource;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.world.GameType;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.RegistryObject;
import reforge.GapingVoid;
import reforge.InfinityArmorItem;
import reforge.PetBlackHole;
import reforge.Reforge;

public class ArmorAndVoidTests {
    private static ServerPlayerEntity survivor(TestHelper helper) {
        // Fake players shrug off all damage, which would hide whether the armor works.
        StandIn player = new StandIn(helper.getLevel(), new GameProfile(UUID.randomUUID(), "tester")) {
            @Override
            public boolean isInvulnerableTo(DamageSource source) {
                return false;
            }
        };
        player.gameMode.setGameModeForPlayer(GameType.SURVIVAL);
        Vec3d position = helper.absoluteVec(new Vec3d(8.5, 9.0, 8.5));
        player.moveTo(position.x, position.y, position.z, 0.0F, 0.0F);
        return player;
    }

    /** As if loaded from a saved world. */
    private static GapingVoid voidOf(TestHelper helper, UUID owner) {
        GapingVoid gapingVoid = new GapingVoid(Reforge.GAPING_VOID.get(), helper.getLevel());
        CompoundNBT saved = new CompoundNBT();
        saved.putUUID("Owner", owner);
        gapingVoid.load(saved);
        return gapingVoid;
    }

    private static void runWholeVoid(TestHelper helper, GapingVoid gapingVoid) {
        TestHelper.move(gapingVoid, helper.absoluteVec(new Vec3d(8.5, 8.5, 8.5)));
        for (int tick = 0; tick <= GapingVoid.LIFETIME; tick++) {
            gapingVoid.tick();
        }
        Check.that(gapingVoid.removed, "void never closed");
        for (BlockPos pos : BlockPos.betweenClosed(7, 7, 7, 9, 7, 9)) {
            helper.assertBlockPresent(Blocks.DIRT, pos);
        }
    }

    @GameTest
    public static void voidBreaksOnlyWhatItsOwnerMay(TestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(7, 7, 7, 9, 7, 9)) {
            helper.setBlock(pos, Blocks.DIRT);
        }
        ServerPlayerEntity player = joinedPlayer(helper);
        wearEverything(player);
        UUID owner = player.getUUID();
        Check.that(voidOf(helper, owner).saveWithoutId(new CompoundNBT()).getUUID("Owner").equals(owner), "owner was forgotten");
        AtomicInteger refusals = new AtomicInteger();
        Consumer<BlockEvent.BreakEvent> landClaim = event -> {
            if (event.getPlayer().getUUID().equals(owner)) {
                refusals.incrementAndGet();
                event.setCanceled(true);
            }
        };
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, BlockEvent.BreakEvent.class, landClaim);
        try {
            runWholeVoid(helper, voidOf(helper, owner));
        } finally {
            MinecraftForge.EVENT_BUS.unregister(landClaim);
        }
        Check.that(refusals.get() > 0, "nobody was asked");
        player.gameMode.setGameModeForPlayer(GameType.ADVENTURE);
        runWholeVoid(helper, voidOf(helper, owner));
        player.gameMode.setGameModeForPlayer(GameType.SURVIVAL);
        helper.getLevel().getServer().getPlayerList().remove(player);
        runWholeVoid(helper, voidOf(helper, owner));
        runWholeVoid(helper, new GapingVoid(Reforge.GAPING_VOID.get(), helper.getLevel()));
        helper.succeed();
    }

    private static ServerPlayerEntity joinedPlayer(TestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayerEntity player = new ServerPlayerEntity(server, helper.getLevel(), new GameProfile(UUID.randomUUID(), "joined"), new PlayerInteractionManager(helper.getLevel()));
        // Minecraft's own mock player has no channel, which Forge needs.
        NetworkManager connection = new NetworkManager(PacketDirection.SERVERBOUND);
        EmbeddedChannel channel = new EmbeddedChannel(connection);
        // What the handshake would have left behind.
        channel.attr(AttributeKey.<String>valueOf("fml:netversion")).set(FMLNetworkConstants.NETVERSION);
        server.getPlayerList().placeNewPlayer(connection, player);
        player.gameMode.setGameModeForPlayer(GameType.SURVIVAL);
        Vec3d position = helper.absoluteVec(new Vec3d(8.5, 9.0, 8.5));
        player.moveTo(position.x, position.y, position.z, 0.0F, 0.0F);
        return player;
    }

    private static float healthLostTo(TestHelper helper, UUID owner, ServerPlayerEntity victim) {
        GapingVoid gapingVoid = new GapingVoid(Reforge.GAPING_VOID.get(), helper.getLevel());
        CompoundNBT saved = new CompoundNBT();
        saved.putUUID("Owner", owner);
        saved.putInt("Age", 100);
        gapingVoid.load(saved);
        TestHelper.move(gapingVoid, victim.position());
        float before = victim.getHealth();
        gapingVoid.tick();
        return before - victim.getHealth();
    }

    @GameTest(timeoutTicks = 200)
    public static void voidFollowsPvpSetting(TestHelper helper) {
        // Fake players can never fight, so this needs two that really joined.
        ServerPlayerEntity owner = joinedPlayer(helper);
        ServerPlayerEntity other = joinedPlayer(helper);
        // Players can't be hurt for their first 60 ticks.
        helper.runAfterDelay(80, () -> {
            MinecraftServer server = helper.getLevel().getServer();
            boolean pvp = server.isPvpAllowed();
            float withPvpOff;
            float fromOffline;
            float withPvpOn;
            try {
                server.setPvpAllowed(false);
                withPvpOff = healthLostTo(helper, owner.getUUID(), other);
                server.setPvpAllowed(true);
                fromOffline = healthLostTo(helper, UUID.randomUUID(), other);
                withPvpOn = healthLostTo(helper, owner.getUUID(), other);
            } finally {
                server.setPvpAllowed(pvp);
                server.getPlayerList().remove(owner);
                server.getPlayerList().remove(other);
            }
            Check.that(withPvpOff == 0.0F, "hurt another player with PvP off");
            Check.that(fromOffline == 0.0F, "hurt a player for an offline owner");
            Check.that(withPvpOn > 0.0F, "did not hurt another player with PvP on");
            helper.succeed();
        });
    }

    @GameTest
    public static void advancementsLoadAndGodsCanBleed(TestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        for (String name : Arrays.asList("crystal_matrix", "dire_crafting", "dire_uncrafting", "collector", "neutronium", "singularity", "catalyst", "infinity", "creative_kill")) {
            Check.that(server.getAdvancements().getAdvancement(new ResourceLocation(Reforge.MOD_ID, name)) != null, name + " did not load");
        }
        ServerPlayerEntity killer = joinedPlayer(helper);
        ServerPlayerEntity god = joinedPlayer(helper);
        god.gameMode.setGameModeForPlayer(GameType.CREATIVE);
        BlockPos table = new BlockPos(8, 8, 8);
        helper.setBlock(table, Reforge.EXTREME_CRAFTING_TABLE.get());
        boolean pvp = server.isPvpAllowed();
        boolean spared;
        boolean killed;
        try {
            killer.setItemInHand(Hand.MAIN_HAND, new ItemStack(Reforge.INFINITY_SWORD.get()));
            server.setPvpAllowed(false);
            killer.attack(god);
            spared = god.isAlive();
            server.setPvpAllowed(true);
            killer.attack(god);
            killed = god.getHealth() <= 0.0F;
            killer.gameMode.destroyBlock(helper.absolutePos(table));
        } finally {
            server.setPvpAllowed(pvp);
            server.getPlayerList().remove(killer);
            server.getPlayerList().remove(god);
        }
        Check.that(spared, "killed with PvP off");
        Check.that(killed, "the god lived");
        for (String name : Arrays.asList("creative_kill", "dire_uncrafting")) {
            Check.that(killer.getAdvancements().getOrStartProgress(server.getAdvancements().getAdvancement(new ResourceLocation(Reforge.MOD_ID, name))).isDone(), name + " was not awarded");
        }
        helper.succeed();
    }

    @GameTest
    public static void helmetGivesNightVisionOnlyWhileWorn(TestHelper helper) {
        ServerPlayerEntity player = survivor(helper);
        ItemStack helmet = new ItemStack(Reforge.INFINITY_HELMET.get());
        player.setItemSlot(EquipmentSlotType.HEAD, helmet);
        helmet.onArmorTick(helper.getLevel(), player);
        EffectInstance given = player.getEffect(Effects.NIGHT_VISION);
        Check.that(given != null && given.getDuration() > 200 && !given.isVisible(), "no steady night vision");
        for (int tick = 0; tick < 1000; tick++) {
            given.tick(player, () -> { });
            helmet.onArmorTick(helper.getLevel(), player);
            given = player.getEffect(Effects.NIGHT_VISION);
            Check.that(!(given.getDuration() <= 200), "night vision flickers");
        }
        player.setItemSlot(EquipmentSlotType.HEAD, ItemStack.EMPTY);
        InfinityArmorItem.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        Check.that(!(player.hasEffect(Effects.NIGHT_VISION)), "night vision stayed without the helmet");

        player.addEffect(new EffectInstance(Effects.NIGHT_VISION, 3600));
        player.setItemSlot(EquipmentSlotType.HEAD, helmet);
        helmet.onArmorTick(helper.getLevel(), player);
        player.setItemSlot(EquipmentSlotType.HEAD, ItemStack.EMPTY);
        InfinityArmorItem.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        Check.that(player.hasEffect(Effects.NIGHT_VISION), "the helmet took a potion's effect away");
        helper.succeed();
    }

    private static PetBlackHole letOut(TestHelper helper, ServerPlayerEntity owner) {
        owner.setItemInHand(Hand.MAIN_HAND, new ItemStack(Reforge.PET_BLACK_HOLE.get()));
        owner.getMainHandItem().use(helper.getLevel(), owner, Hand.MAIN_HAND);
        Check.that(owner.getMainHandItem().isEmpty(), "the item was not used up");
        return helper.getLevel().getEntitiesOfClass(PetBlackHole.class, owner.getBoundingBox().inflate(6.0), PetBlackHole::isAlive).get(0);
    }

    @GameTest
    public static void petEatsOnlyWhatItsOwnerThrows(TestHelper helper) {
        ServerPlayerEntity owner = survivor(helper);
        helper.getLevel().addNewPlayer(owner);
        PetBlackHole pet = letOut(helper, owner);
        ItemEntity loot = helper.spawnItem(Items.DIAMOND, 8.5F, 9.0F, 8.5F);
        loot.setNoGravity(true);
        ItemEntity junk = owner.drop(new ItemStack(Items.COBBLESTONE, 64), false, true);
        junk.setNoGravity(true);
        helper.runAfterDelay(60, () -> {
            boolean junkEaten = junk.removed;
            boolean lootSafe = !loot.removed;
            int mass = pet.mass();
            pet.remove();
            loot.remove();
            helper.getLevel().removePlayerImmediately(owner);
            Check.that(junkEaten && mass == 64, "junk was not eaten, mass " + mass);
            Check.that(lootSafe, "it ate something nobody threw");
            helper.succeed();
        });
    }

    @GameTest
    public static void petGrowsPaysCalmsAndKeepsItsSize(TestHelper helper) {
        ServerPlayerEntity owner = survivor(helper);
        PetBlackHole pet = letOut(helper, owner);
        float smallest = pet.diameter(1.0F);
        for (int meal = 0; meal < 4; meal++) {
            pet.feed(256);
            for (int pat = 0; pat < 4; pat++) {
                pet.interact(owner, Hand.MAIN_HAND);
            }
        }
        Check.that(pet.diameter(1.0F) > smallest * 5.0F && pet.getBbWidth() == pet.diameter(1.0F), "it did not grow");
        List<ItemEntity> gifts = helper.getLevel().getEntitiesOfClass(ItemEntity.class, pet.getBoundingBox().inflate(3.0), ItemEntity::isAlive);
        Check.that(gifts.size() == 1 && Reforge.SINGULARITIES.values().stream().anyMatch(item -> gifts.get(0).getItem().getItem() == item.get()), "no singularity");
        gifts.forEach(ItemEntity::remove);

        pet.feed(PetBlackHole.FULL + 1);
        Check.that(pet.isCollapsing(), "overfeeding did nothing");
        ServerPlayerEntity stranger = survivor(helper);
        for (int pat = 0; pat < 10; pat++) {
            pet.interact(stranger, Hand.MAIN_HAND);
        }
        Check.that(pet.isCollapsing(), "a stranger could touch it");
        for (int pat = 0; pat < 5; pat++) {
            pet.interact(owner, Hand.MAIN_HAND);
        }
        Check.that(!(pet.isCollapsing()), "petting did not calm it");

        int mass = pet.mass();
        owner.setShiftKeyDown(true);
        pet.interact(owner, Hand.MAIN_HAND);
        Check.that(pet.removed && owner.getMainHandItem().getItem() == Reforge.PET_BLACK_HOLE.get(), "could not pick it up");
        owner.getMainHandItem().use(helper.getLevel(), owner, Hand.MAIN_HAND);
        PetBlackHole again = helper.getLevel().getEntitiesOfClass(PetBlackHole.class, owner.getBoundingBox().inflate(6.0), PetBlackHole::isAlive).get(0);
        Check.that(again.mass() == mass, "it lost its size");
        again.remove();
        helper.succeed();
    }

    @GameTest(timeoutTicks = 300)
    public static void ignoredPetCollapses(TestHelper helper) {
        ServerPlayerEntity owner = survivor(helper);
        wearEverything(owner);
        helper.getLevel().addNewPlayer(owner);
        PetBlackHole pet = letOut(helper, owner);
        pet.feed(PetBlackHole.FULL + 1);
        AxisAlignedBB area = owner.getBoundingBox().inflate(12.0);
        helper.runAfterDelay(PetBlackHole.COLLAPSE_TICKS + 10, () -> {
            List<GapingVoid> voids = helper.getLevel().getEntitiesOfClass(GapingVoid.class, area, GapingVoid::isAlive);
            helper.getLevel().removePlayerImmediately(owner);
            voids.forEach(GapingVoid::remove);
            Check.that(pet.removed && voids.size() == 1, "it did not collapse");
            helper.succeed();
        });
    }

    private static void wearEverything(ServerPlayerEntity player) {
        for (RegistryObject<Item> piece : Arrays.asList(Reforge.INFINITY_HELMET, Reforge.INFINITY_BREASTPLATE, Reforge.INFINITY_LEGGINGS, Reforge.INFINITY_BOOTS)) {
            player.setItemSlot(((ArmorItem) piece.get()).getSlot(), new ItemStack(piece.get()));
        }
    }

    @GameTest
    public static void fullSetStopsEverythingButTheSword(TestHelper helper) {
        ServerPlayerEntity player = survivor(helper);
        wearEverything(player);
        Check.that(!(player.hurt(DamageSource.OUT_OF_WORLD, 1000.0F)), "the void hurt a full set");
        player.setItemSlot(EquipmentSlotType.FEET, ItemStack.EMPTY);
        Check.that(!(InfinityArmorItem.hasFullSet(player)), "three pieces count as a full set");
        helper.succeed();
    }

    @GameTest
    public static void piecesFeedCleanseAndGrantFlight(TestHelper helper) {
        ServerPlayerEntity player = survivor(helper);
        wearEverything(player);
        player.getFoodData().setFoodLevel(1);
        player.setAirSupply(1);
        player.setSecondsOnFire(10);
        player.addEffect(new EffectInstance(Effects.WITHER, 200));
        player.addEffect(new EffectInstance(Effects.REGENERATION, 200));
        for (ItemStack piece : player.getArmorSlots()) {
            piece.onArmorTick(helper.getLevel(), player);
        }
        InfinityArmorItem.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        Check.that(player.getFoodData().getFoodLevel() == 20 && player.getAirSupply() == player.getMaxAirSupply(), "helmet did not feed");
        Check.that(!player.isOnFire() && !player.hasEffect(Effects.WITHER) && player.hasEffect(Effects.REGENERATION), "wrong effects removed");
        Check.that(player.abilities.mayfly, "no flight");
        player.setItemSlot(EquipmentSlotType.CHEST, ItemStack.EMPTY);
        InfinityArmorItem.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        Check.that(!(player.abilities.mayfly), "flight stayed after taking the breastplate off");
        helper.succeed();
    }

    @GameTest(timeoutTicks = 260)
    public static void endestPearlOpensVoidThatEatsAndCollapses(TestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(4, 4, 4, 12, 7, 12)) {
            helper.setBlock(pos, Blocks.DIRT);
        }
        helper.setBlock(8, 7, 7, Blocks.OBSIDIAN);
        PigEntity pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(9, 8, 8));
        ServerPlayerEntity player = joinedPlayer(helper);
        wearEverything(player);
        player.xRot = 90.0F;
        player.setItemInHand(Hand.MAIN_HAND, new ItemStack(Reforge.ENDEST_PEARL.get(), 2));
        player.getMainHandItem().use(helper.getLevel(), player, Hand.MAIN_HAND);
        Check.that(player.getMainHandItem().getCount() == 1, "pearl was not used up");
        AxisAlignedBB area = new AxisAlignedBB(helper.absolutePos(new BlockPos(8, 8, 8))).inflate(12.0);
        helper.runAfterDelay(100, () -> {
            Check.that(helper.getLevel().getEntitiesOfClass(GapingVoid.class, area, GapingVoid::isAlive).size() == 1, "no void opened");
            helper.assertBlockNotPresent(Blocks.DIRT, 8, 7, 8);
            helper.assertBlockPresent(Blocks.OBSIDIAN, 8, 7, 7);
            Check.that(pig.getHealth() <= 0.0F, "pig survived");
        });
        helper.runAfterDelay(230, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            Check.that(helper.getLevel().getEntitiesOfClass(GapingVoid.class, area, GapingVoid::isAlive).isEmpty(), "void never closed");
            helper.succeed();
        });
    }
}
