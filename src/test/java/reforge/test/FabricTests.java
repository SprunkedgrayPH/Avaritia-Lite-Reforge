package reforge.test;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import reforge.AreaMode;
import reforge.Reforge;
import reforge.Registered;

/** What the game itself does on other loaders, and this mod has to do here. */
public class FabricTests {
    @GameTest(template = "avaritia:empty")
    public static void infinityItemsHaveRedNames(GameTestHelper helper) {
        Check.that(isRed(new ItemStack(Reforge.INFINITY_SWORD.get())) && isRed(new ItemStack(Reforge.INFINITY_BOOTS.get()))
                && isRed(new ItemStack(Reforge.INFINITY_INGOT.get())), "an infinity item is not red");
        Check.that(!(isRed(new ItemStack(Items.DIAMOND_SWORD)) || isRed(new ItemStack(Reforge.NEUTRON_PILE.get()))), "something else is red");
        helper.succeed();
    }

    private static boolean isRed(ItemStack stack) {
        Component name = stack.getHoverName();
        return TextColor.fromLegacyFormat(ChatFormatting.RED).equals(name.getStyle().getColor());
    }

    @GameTest(template = "avaritia:empty")
    public static void bootsJumpHigher(GameTestHelper helper) {
        ServerPlayer player = ArmorAndVoidTests.survivor(helper);
        player.jumpFromGround();
        double plain = player.getDeltaMovement().y;
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Reforge.INFINITY_BOOTS.get()));
        player.jumpFromGround();
        double boosted = player.getDeltaMovement().y;
        Check.that(plain > 0.3 && boosted > plain + 0.3, "jumped " + plain + ", then " + boosted);
        helper.succeed();
    }

    @GameTest(template = "avaritia:empty")
    public static void chestplateLetsPlayersFlyOnlyWhileWorn(GameTestHelper helper) {
        ServerPlayer player = ArmorAndVoidTests.survivor(helper);
        for (boolean worn : List.of(true, false)) {
            player.setItemSlot(EquipmentSlot.CHEST, worn ? new ItemStack(Reforge.INFINITY_BREASTPLATE.get()) : ItemStack.EMPTY);
            player.doTick();
            Check.that(player.getAbilities().mayfly == worn, worn ? "can't fly" : "can still fly");
        }
        helper.succeed();
    }

    @GameTest(template = "avaritia:empty")
    public static void areaModeDigsAsFastInTheAir(GameTestHelper helper) {
        ServerPlayer player = ArmorAndVoidTests.survivor(helper);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Reforge.INFINITY_SHOVEL.get()));
        player.setShiftKeyDown(true);
        player.getMainHandItem().use(helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND);
        Check.that(AreaMode.isOn(player.getMainHandItem()), "the mode did not change");
        player.setOnGround(true);
        float standing = player.getDestroySpeed(Blocks.DIRT.defaultBlockState());
        player.setOnGround(false);
        Check.that(player.getDestroySpeed(Blocks.DIRT.defaultBlockState()) == standing, "flying slows it down");
        helper.succeed();
    }

    @GameTest(template = "avaritia:empty")
    public static void creativeTabHasEverythingButTheEmptyCluster(GameTestHelper helper) {
        for (Registered<Item> item : Reforge.ITEMS.getEntries()) {
            Check.that((item.get().getItemCategory() == null) == (item == Reforge.MATTER_CLUSTER), item.getId() + " is wrong about the creative tab");
        }
        helper.succeed();
    }
}
