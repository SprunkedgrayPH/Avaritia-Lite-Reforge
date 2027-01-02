package reforge.test;

import java.util.ArrayList;
import reforge.MatterClusterItem;
import java.util.stream.Stream;
import java.util.stream.Collectors;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.client.CameraType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.Registry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.RegistryObject;
import reforge.ExtremeTableBlockEntity;
import reforge.GapingVoid;
import reforge.MachineBlockEntity;
import reforge.PetBlackHole;
import reforge.Reforge;

/** With SCREENSHOTS=1, runTestClient makes a flat world, saves pictures to run/screenshots and quits. */
@Mod.EventBusSubscriber(modid = Reforge.MOD_ID, value = Dist.CLIENT)
public class Screenshots {
    private static boolean started;
    private static int ticks;

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (System.getenv("SCREENSHOTS") == null || event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!started && minecraft.screen instanceof TitleScreen) {
            started = true;
            minecraft.options.pauseOnLostFocus = false;
            LevelSettings settings = new LevelSettings("screenshots", GameType.SURVIVAL, false, Difficulty.PEACEFUL, true, new GameRules(), DataPackConfig.DEFAULT);
            String name = "screenshots-" + System.currentTimeMillis();
            RegistryAccess.RegistryHolder registries = RegistryAccess.builtin();
            Registry<DimensionType> dimensions = registries.registryOrThrow(Registry.DIMENSION_TYPE_REGISTRY);
            Registry<Biome> biomes = registries.registryOrThrow(Registry.BIOME_REGISTRY);
            minecraft.createLevel(name, settings, registries, new WorldGenSettings(1L, false, false, WorldGenSettings.withOverworld(dimensions,
                    DimensionType.defaultDimensions(dimensions, biomes, registries.registryOrThrow(Registry.NOISE_GENERATOR_SETTINGS_REGISTRY), 1L),
                    new FlatLevelSource(FlatLevelGeneratorSettings.getDefault(biomes)))));
        }
        if (minecraft.player == null || minecraft.getSingleplayerServer() == null) {
            return;
        }
        // So that nothing covers the pictures.
        minecraft.getToasts().clear();
        minecraft.gui.getChat().clearMessages(true);
        switch (ticks++) {
            case 40:
                onServer(player -> {
                List<RegistryObject<Item>> items = new ArrayList<>(Reforge.ITEMS.getEntries());
                for (int slot = 0; slot < items.size(); slot++) {
                    player.inventory.items.set((slot + 9) % 36, new ItemStack(items.get(slot).get()));
                }
                player.inventory.items.set(0, new ItemStack(Reforge.INFINITY_SWORD.get()));
                player.inventory.items.set(8, MatterClusterItem.bundle(Stream.generate(() -> new ItemStack(Items.COBBLESTONE, 64)).limit(32).collect(Collectors.toList())).get(0));
                // The mouse rests on this slot, so the inventory picture shows the rainbow name.
                player.inventory.items.set(13, new ItemStack(Reforge.INFINITY_SWORD.get()));
                player.inventory.selected = 0;
                BlockPos pos = player.blockPosition().south(3);
                player.level.setBlockAndUpdate(pos, Reforge.EXTREME_CRAFTING_TABLE.get().defaultBlockState());
                player.level.setBlockAndUpdate(pos.east(), Reforge.CRYSTAL_MATRIX.get().defaultBlockState());
                player.level.setBlockAndUpdate(pos.west(), Reforge.NEUTRONIUM_BLOCK.get().defaultBlockState());
                player.level.setBlockAndUpdate(pos.west(2), Reforge.INFINITY_BLOCK.get().defaultBlockState());
                player.level.setBlockAndUpdate(pos.above(), Reforge.COMPRESSOR.get().defaultBlockState());
                player.level.setBlockAndUpdate(pos.east().above(), Reforge.NEUTRON_COLLECTOR.get().defaultBlockState());
                player.teleportTo(player.getLevel(), player.getX(), player.getY(), player.getZ(), 0.0F, 25.0F);
            });
                break;
            case 100:
                save(minecraft, "1-hand.png");
                break;
            case 105:
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                break;
            case 115:
                save(minecraft, "2-third-person.png");
                break;
            case 120:
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                minecraft.setScreen(new InventoryScreen(minecraft.player));
                break;
            case 130:
                save(minecraft, "3-inventory.png");
                break;
            case 135:
                onServer(player -> {
                ExtremeTableBlockEntity table = (ExtremeTableBlockEntity) player.level.getBlockEntity(player.blockPosition().south(3));
                player.openMenu(table);
                for (int slot = 0; slot < 9; slot++) {
                    player.containerMenu.getSlot(slot + 1).set(new ItemStack(slot % 2 == 0 ? Reforge.INFINITY_INGOT.get() : Reforge.NEUTRONIUM_INGOT.get()));
                }
            });
                break;
            case 150:
                save(minecraft, "4-table.png");
                break;
            case 155:
                onServer(player -> {
                player.openMenu((MachineBlockEntity) player.level.getBlockEntity(player.blockPosition().south(3).above()));
                player.containerMenu.getSlot(1).set(new ItemStack(Items.GOLD_BLOCK, 33));
            });
                break;
            case 200:
                save(minecraft, "5-compressor.png");
                break;
            case 205:
                onServer(player -> player.openMenu((MachineBlockEntity) player.level.getBlockEntity(player.blockPosition().south(3).east().above())));
                break;
            case 220:
                save(minecraft, "6-collector.png");
                break;
            case 225:
                minecraft.setScreen(null);
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                onServer(player -> {
                    player.closeContainer();
                    player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Reforge.INFINITY_HELMET.get()));
                    player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Reforge.INFINITY_BREASTPLATE.get()));
                    player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Reforge.INFINITY_LEGGINGS.get()));
                    player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Reforge.INFINITY_BOOTS.get()));
                    player.getLevel().setDayTime(14000L);
                    player.teleportTo(player.getLevel(), player.getX(), player.getY(), player.getZ(), 0.0F, 0.0F);
                });
                break;
            case 250:
                save(minecraft, "7-armor.png");
                break;
            case 252:
                onServer(player -> player.teleportTo(player.getLevel(), player.getX(), player.getY() + 3.0, player.getZ() - 8.0, 180.0F, 0.0F));
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                break;
            case 256:
                minecraft.player.abilities.flying = true;
                minecraft.player.onUpdateAbilities();
                break;
            case 270:
                save(minecraft, "8-wings.png");
                break;
            case 272:
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
                onServer(player -> {
                    player.inventory.items.set(0, new ItemStack(Reforge.INFINITY_BOW.get()));
                    player.getLevel().setDayTime(6000L);
                    GapingVoid.open(player.level, player.position().add(0.0, 1.0, -14.0), null);
                });
                break;
            case 280:
                minecraft.options.keyUse.setDown(true);
                break;
            case 313:
                save(minecraft, "9-bow-and-void.png");
                break;
            case 316:
                minecraft.options.keyUse.setDown(false);
                break;
            case 320:
                onServer(player -> {
                player.getLevel().getEntitiesOfClass(GapingVoid.class, player.getBoundingBox().inflate(40.0)).forEach(GapingVoid::remove);
                player.teleportTo(player.getLevel(), player.getX(), player.getY(), player.getZ() - 40.0, 180.0F, 5.0F);
                PetBlackHole pet = new PetBlackHole(player);
                pet.feed(300);
                player.level.addFreshEntity(pet);
            });
                break;
            case 322:
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                break;
            case 350:
                save(minecraft, "10-pet.png");
                break;
            case 355:
                minecraft.stop();
                break;
            default:
                break;
        }
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().get(0)));
    }

    private static void save(Minecraft minecraft, String name) {
        Screenshot.grab(minecraft.gameDirectory, name, minecraft.getWindow().getWidth(), minecraft.getWindow().getHeight(), minecraft.getMainRenderTarget(), message -> { });
    }
}
