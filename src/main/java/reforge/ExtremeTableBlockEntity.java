package reforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class ExtremeTableBlockEntity extends BlockEntity implements MenuProvider {
    final NonNullList<ItemStack> items = NonNullList.withSize(ExtremeTableMenu.GRID_SIZE * ExtremeTableMenu.GRID_SIZE, ItemStack.EMPTY);
    /** Only one player at a time: two open screens could each take a result for the same ingredients. */
    @Nullable Player user;

    public ExtremeTableBlockEntity(BlockPos pos, BlockState state) {
        super(Reforge.EXTREME_TABLE_ENTITY.get(), pos, state);
    }

    boolean isInUse() {
        return user != null && user.isAlive() && user.containerMenu instanceof ExtremeTableMenu menu && menu.isFor(this);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        user = player;
        return new ExtremeTableMenu(id, inventory, this);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        super.save(tag);
        ContainerHelper.saveAllItems(tag, items);
        return tag;
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.clear();
        ContainerHelper.loadAllItems(tag, items);
    }
}
