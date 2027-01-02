package reforge.test;

import java.util.ArrayList;
import reforge.MatterClusterItem;
import java.util.stream.Stream;
import java.util.stream.Collectors;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.client.gui.screen.MainMenuScreen;
import net.minecraft.client.gui.screen.inventory.InventoryScreen;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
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
        if (!started && minecraft.screen instanceof MainMenuScreen) {
            started = true;
            minecraft.options.pauseOnLostFocus = false;
            String name = "screenshots-" + System.currentTimeMillis();
            minecraft.selectLevel(name, name, new WorldSettings(1L, GameType.SURVIVAL, false, false, WorldType.FLAT));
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
                BlockPos pos = new BlockPos(player).south(3);
                player.level.setBlockAndUpdate(pos, Reforge.EXTREME_CRAFTING_TABLE.get().defaultBlockState());
                player.level.setBlockAndUpdate(pos.east(), Reforge.CRYSTAL_MATRIX.get().defaultBlockState());
                player.level.setBlockAndUpdate(pos.west(), Reforge.NEUTRONIUM_BLOCK.get().defaultBlockState());
                player.level.setBlockAndUpdate(pos.west(2), Reforge.INFINITY_BLOCK.get().defaultBlockState());
                player.level.setBlockAndUpdate(pos.above(), Reforge.COMPRESSOR.get().defaultBlockState());
                player.level.setBlockAndUpdate(pos.east().above(), Reforge.NEUTRON_COLLECTOR.get().defaultBlockState());
                player.teleportTo(player.getLevel(), player.x, player.y, player.z, 0.0F, 25.0F);
            });
                break;
            case 100:
                save(minecraft, "1-hand.png");
                break;
            case 105:
                minecraft.options.thirdPersonView = 2;
                break;
            case 115:
                save(minecraft, "2-third-person.png");
                break;
            case 120:
                minecraft.options.thirdPersonView = 0;
                minecraft.setScreen(new InventoryScreen(minecraft.player));
                break;
            case 130:
                save(minecraft, "3-inventory.png");
                break;
            case 135:
                onServer(player -> {
                ExtremeTableBlockEntity table = (ExtremeTableBlockEntity) player.level.getBlockEntity(new BlockPos(player).south(3));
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
                player.openMenu((MachineBlockEntity) player.level.getBlockEntity(new BlockPos(player).south(3).above()));
                player.containerMenu.getSlot(1).set(new ItemStack(Items.GOLD_BLOCK, 33));
            });
                break;
            case 200:
                save(minecraft, "5-compressor.png");
                break;
            case 205:
                onServer(player -> player.openMenu((MachineBlockEntity) player.level.getBlockEntity(new BlockPos(player).south(3).east().above())));
                break;
            case 220:
                save(minecraft, "6-collector.png");
                break;
            case 225:
                minecraft.setScreen(null);
                minecraft.options.thirdPersonView = 2;
                onServer(player -> {
                    player.closeContainer();
                    player.setItemSlot(EquipmentSlotType.HEAD, new ItemStack(Reforge.INFINITY_HELMET.get()));
                    player.setItemSlot(EquipmentSlotType.CHEST, new ItemStack(Reforge.INFINITY_BREASTPLATE.get()));
                    player.setItemSlot(EquipmentSlotType.LEGS, new ItemStack(Reforge.INFINITY_LEGGINGS.get()));
                    player.setItemSlot(EquipmentSlotType.FEET, new ItemStack(Reforge.INFINITY_BOOTS.get()));
                    player.getLevel().setDayTime(14000L);
                    player.teleportTo(player.getLevel(), player.x, player.y, player.z, 0.0F, 0.0F);
                });
                break;
            case 250:
                save(minecraft, "7-armor.png");
                break;
            case 252:
                onServer(player -> player.teleportTo(player.getLevel(), player.x, player.y + 3.0, player.z - 8.0, 180.0F, 0.0F));
                minecraft.options.thirdPersonView = 1;
                break;
            case 256:
                minecraft.player.abilities.flying = true;
                minecraft.player.onUpdateAbilities();
                break;
            case 270:
                save(minecraft, "8-wings.png");
                break;
            case 272:
                minecraft.options.thirdPersonView = 0;
                onServer(player -> {
                    player.inventory.items.set(0, new ItemStack(Reforge.INFINITY_BOW.get()));
                    player.getLevel().setDayTime(6000L);
                    GapingVoid.open(player.level, player.position().add(0.0, 1.0, -14.0), null);
                });
                break;
            case 280:
                KeyBinding.set(minecraft.options.keyUse.getKey(), true);
                break;
            case 313:
                save(minecraft, "9-bow-and-void.png");
                break;
            case 316:
                KeyBinding.set(minecraft.options.keyUse.getKey(), false);
                break;
            case 320:
                onServer(player -> {
                player.getLevel().getEntitiesOfClass(GapingVoid.class, player.getBoundingBox().inflate(40.0)).forEach(GapingVoid::remove);
                player.teleportTo(player.getLevel(), player.x, player.y, player.z - 40.0, 180.0F, 5.0F);
                PetBlackHole pet = new PetBlackHole(player);
                pet.feed(300);
                player.level.addFreshEntity(pet);
            });
                break;
            case 322:
                minecraft.options.thirdPersonView = 2;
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

    private static void onServer(Consumer<ServerPlayerEntity> action) {
        IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().get(0)));
    }

    private static void save(Minecraft minecraft, String name) {
        ScreenShotHelper.grab(minecraft.gameDirectory, name, minecraft.window.getWidth(), minecraft.window.getHeight(), minecraft.getMainRenderTarget(), message -> { });
    }
}
