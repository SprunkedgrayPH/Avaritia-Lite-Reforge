package reforge.test;

import java.util.Arrays;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import reforge.AreaMode;
import reforge.Reforge;
import reforge.Registered;

/** What the game itself does on other loaders, and this mod has to do here. */
public class FabricTests {
    @GameTest
    public static void infinityItemsHaveRedNames(TestHelper helper) {
        Check.that(isRed(new ItemStack(Reforge.INFINITY_SWORD.get())) && isRed(new ItemStack(Reforge.INFINITY_BOOTS.get()))
                && isRed(new ItemStack(Reforge.INFINITY_INGOT.get())), "an infinity item is not red");
        Check.that(!(isRed(new ItemStack(Items.DIAMOND_SWORD)) || isRed(new ItemStack(Reforge.NEUTRON_PILE.get()))), "something else is red");
        helper.succeed();
    }

    private static boolean isRed(ItemStack stack) {
        Component name = stack.getHoverName();
        return name.getStyle().getColor() == ChatFormatting.RED;
    }

    @GameTest
    public static void bootsJumpHigher(TestHelper helper) {
        ServerPlayer player = ArmorAndVoidTests.survivor(helper);
        player.jumpFromGround();
        double plain = player.getDeltaMovement().y;
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Reforge.INFINITY_BOOTS.get()));
        player.jumpFromGround();
        double boosted = player.getDeltaMovement().y;
        Check.that(plain > 0.3 && boosted > plain + 0.3, "jumped " + plain + ", then " + boosted);
        helper.succeed();
    }

    @GameTest
    public static void chestplateLetsPlayersFlyOnlyWhileWorn(TestHelper helper) {
        ServerPlayer player = ArmorAndVoidTests.survivor(helper);
        for (boolean worn : Arrays.asList(true, false)) {
            player.setItemSlot(EquipmentSlot.CHEST, worn ? new ItemStack(Reforge.INFINITY_BREASTPLATE.get()) : ItemStack.EMPTY);
            player.doTick();
            Check.that(player.abilities.mayfly == worn, worn ? "can't fly" : "can still fly");
        }
        helper.succeed();
    }

    @GameTest
    public static void areaModeDigsAsFastInTheAir(TestHelper helper) {
        ServerPlayer player = ArmorAndVoidTests.survivor(helper);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Reforge.INFINITY_SHOVEL.get()));
        player.setShiftKeyDown(true);
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        Check.that(AreaMode.isOn(player.getMainHandItem()), "the mode did not change");
        player.onGround = true;
        float standing = player.getDestroySpeed(Blocks.DIRT.defaultBlockState());
        player.onGround = false;
        Check.that(player.getDestroySpeed(Blocks.DIRT.defaultBlockState()) == standing, "flying slows it down");
        helper.succeed();
    }

    @GameTest
    public static void creativeTabHasEverythingButTheEmptyCluster(TestHelper helper) {
        for (Registered<Item> item : Reforge.ITEMS.getEntries()) {
            Check.that((item.get().getItemCategory() == null) == (item == Reforge.MATTER_CLUSTER), item.getId() + " is wrong about the creative tab");
        }
        helper.succeed();
    }

    @GameTest
    public static void menusOpenOnARealServer(TestHelper helper) {
        ServerPlayer player = ArmorAndVoidTests.survivor(helper);
        BlockPos pos = new BlockPos(8, 8, 8);
        for (Registered<Block> block : Arrays.asList(Reforge.EXTREME_CRAFTING_TABLE, Reforge.NEUTRON_COLLECTOR, Reforge.COMPRESSOR)) {
            helper.setBlock(pos, block.get());
            BlockHitResult hit = new BlockHitResult(new Vec3(helper.absolutePos(pos)).add(0.5, 0.5, 0.5), Direction.UP, helper.absolutePos(pos), false);
            helper.getBlockState(pos).use(helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
            Check.that(player.containerMenu != player.inventoryMenu, block.getId() + " did not open");
            player.doCloseContainer();
        }
        helper.succeed();
    }

    @GameTest
    public static void petComesAlongToOtherWorlds(TestHelper helper) {
        ServerPlayer player = ArmorAndVoidTests.joinedPlayer(helper);
        ArmorAndVoidTests.letOut(helper, player);
        ServerLevel nether = player.server.getLevel(DimensionType.NETHER);
        player.teleportTo(nether, 8.0, 200.0, 8.0, 0.0F, 0.0F);
        Check.that(nether.getEntities(Reforge.PET_BLACK_HOLE_ENTITY.get(), pet -> pet.distanceTo(player) < 10.0F).size() == 1, "it stayed behind");
        player.server.getPlayerList().remove(player);
        helper.succeed();
    }

    @GameTest
    public static void preciousItemsSurviveLava(TestHelper helper) {
        ItemEntity sword = helper.spawnItem(Reforge.INFINITY_SWORD.get(), 8.0F, 8.0F, 8.0F);
        ItemEntity pile = helper.spawnItem(Reforge.NEUTRON_PILE.get(), 8.0F, 8.0F, 8.0F);
        sword.hurt(DamageSource.LAVA, 100.0F);
        pile.hurt(DamageSource.LAVA, 100.0F);
        Check.that(sword.isAlive() && !pile.isAlive(), "sword " + sword.isAlive() + ", pile " + pile.isAlive());
        helper.succeed();
    }
}
