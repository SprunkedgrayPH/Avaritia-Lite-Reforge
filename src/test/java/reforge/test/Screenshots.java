package reforge.test;

import reforge.MatterClusterItem;
import java.util.stream.Stream;
import java.util.stream.Collectors;
import java.util.Set;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.api.distmarker.Dist;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import java.util.function.Supplier;
import reforge.ExtremeTableBlockEntity;
import reforge.GapingVoid;
import reforge.MachineBlockEntity;
import reforge.PetBlackHole;
import reforge.Reforge;

/** With SCREENSHOTS=1, runTestClient makes a flat world, saves pictures to run/screenshots and quits. */
@EventBusSubscriber(modid = Reforge.MOD_ID, value = Dist.CLIENT)
public class Screenshots {
    private static boolean started;
    private static int ticks;

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (System.getenv("SCREENSHOTS") == null) {
            return;
        }
        if (!started && minecraft.gui.screen() instanceof TitleScreen) {
            started = true;
            minecraft.options.pauseOnLostFocus = false;
            LevelSettings settings = new LevelSettings("screenshots", GameType.SURVIVAL,
                    new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
            minecraft.createWorldOpenFlows().createFreshLevel("screenshots-" + System.currentTimeMillis(), settings, new WorldOptions(1L, false, false),
                    registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), minecraft.gui.screen());
        }
        if (minecraft.player == null || minecraft.getSingleplayerServer() == null) {
            return;
        }
        // So that nothing covers the pictures.
        minecraft.gui.toastManager().clear();
        minecraft.gui.hud.getChat().clearMessages(true);
        switch (ticks++) {
            case 40 -> onServer(player -> {
                List<Supplier<? extends Item>> items = List.copyOf(Reforge.ITEMS.getEntries());
                for (int slot = 0; slot < items.size(); slot++) {
                    player.getInventory().getNonEquipmentItems().set((slot + 9) % 36, new ItemStack(items.get(slot).get()));
                }
                player.getInventory().getNonEquipmentItems().set(0, new ItemStack(Reforge.INFINITY_SWORD.get()));
                player.getInventory().getNonEquipmentItems().set(8, MatterClusterItem.bundle(Stream.generate(() -> new ItemStack(Items.COBBLESTONE, 64)).limit(32).collect(Collectors.toList()), player.level().registryAccess()).get(0));
                // The mouse rests on this slot, so the inventory picture shows the rainbow name.
                player.getInventory().getNonEquipmentItems().set(13, new ItemStack(Reforge.INFINITY_SWORD.get()));
                player.getInventory().setSelectedSlot(0);
                BlockPos pos = player.blockPosition().south(3);
                player.level().setBlockAndUpdate(pos, Reforge.EXTREME_CRAFTING_TABLE.get().defaultBlockState());
                player.level().setBlockAndUpdate(pos.east(), Reforge.CRYSTAL_MATRIX.get().defaultBlockState());
                player.level().setBlockAndUpdate(pos.west(), Reforge.NEUTRONIUM_BLOCK.get().defaultBlockState());
                player.level().setBlockAndUpdate(pos.west(2), Reforge.INFINITY_BLOCK.get().defaultBlockState());
                player.level().setBlockAndUpdate(pos.above(), Reforge.COMPRESSOR.get().defaultBlockState());
                player.level().setBlockAndUpdate(pos.east().above(), Reforge.NEUTRON_COLLECTOR.get().defaultBlockState());
                player.teleportTo(player.level(), player.getX(), player.getY(), player.getZ(), Set.of(), 0.0F, 25.0F, true);
            });
            case 100 -> save(minecraft, "1-hand.png");
            case 105 -> minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 115 -> save(minecraft, "2-third-person.png");
            case 120 -> {
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                minecraft.gui.setScreen(new InventoryScreen(minecraft.player));
            }
            case 130 -> save(minecraft, "3-inventory.png");
            case 135 -> onServer(player -> {
                ExtremeTableBlockEntity table = (ExtremeTableBlockEntity) player.level().getBlockEntity(player.blockPosition().south(3));
                player.openMenu(table);
                for (int slot = 0; slot < 9; slot++) {
                    player.containerMenu.getSlot(slot + 1).set(new ItemStack(slot % 2 == 0 ? Reforge.INFINITY_INGOT.get() : Reforge.NEUTRONIUM_INGOT.get()));
                }
            });
            case 150 -> save(minecraft, "4-table.png");
            case 155 -> onServer(player -> {
                player.openMenu((MachineBlockEntity) player.level().getBlockEntity(player.blockPosition().south(3).above()));
                player.containerMenu.getSlot(1).set(new ItemStack(Items.GOLD_BLOCK, 33));
            });
            case 200 -> save(minecraft, "5-compressor.png");
            case 205 -> onServer(player -> player.openMenu((MachineBlockEntity) player.level().getBlockEntity(player.blockPosition().south(3).east().above())));
            case 220 -> save(minecraft, "6-collector.png");
            case 225 -> {
                minecraft.gui.setScreen(null);
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                onServer(player -> {
                    player.closeContainer();
                    player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Reforge.INFINITY_HELMET.get()));
                    player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Reforge.INFINITY_BREASTPLATE.get()));
                    player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Reforge.INFINITY_LEGGINGS.get()));
                    player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Reforge.INFINITY_BOOTS.get()));
                    setTime(player.level(), 14000);
                    player.teleportTo(player.level(), player.getX(), player.getY(), player.getZ(), Set.of(), 0.0F, 0.0F, true);
                });
            }
            case 250 -> save(minecraft, "7-armor.png");
            case 252 -> {
                onServer(player -> player.teleportTo(player.level(), player.getX(), player.getY() + 3.0, player.getZ() - 8.0, Set.of(), 180.0F, 0.0F, true));
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case 256 -> {
                minecraft.player.getAbilities().flying = true;
                minecraft.player.onUpdateAbilities();
            }
            case 270 -> save(minecraft, "8-wings.png");
            case 272 -> {
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                onServer(player -> {
                    player.getInventory().getNonEquipmentItems().set(0, new ItemStack(Reforge.INFINITY_BOW.get()));
                    setTime(player.level(), 6000);
                    GapingVoid.open(player.level(), player.position().add(0.0, 1.0, -14.0), null);
                });
            }
            case 280 -> minecraft.options.keyUse.setDown(true);
            case 313 -> save(minecraft, "9-bow-and-void.png");
            case 316 -> minecraft.options.keyUse.setDown(false);
            case 320 -> onServer(player -> {
                player.level().getEntitiesOfClass(GapingVoid.class, player.getBoundingBox().inflate(40.0)).forEach(GapingVoid::discard);
                player.teleportTo(player.level(), player.getX(), player.getY(), player.getZ() - 40.0, Set.of(), 180.0F, 5.0F, true);
                PetBlackHole pet = new PetBlackHole(player);
                pet.feed(300);
                player.level().addFreshEntity(pet);
            });
            case 322 -> minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 350 -> save(minecraft, "10-pet.png");
            case 355 -> minecraft.stop();
            default -> { }
        }
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().get(0)));
    }

    private static void save(Minecraft minecraft, String name) {
        Screenshot.grab(minecraft.gameDirectory, name, minecraft.gameRenderer.mainRenderTarget(), 1, message -> { });
    }

    private static void setTime(ServerLevel level, long time) {
        level.clockManager().setTotalTicks(level.registryAccess().getOrThrow(WorldClocks.OVERWORLD), time);
    }
}
