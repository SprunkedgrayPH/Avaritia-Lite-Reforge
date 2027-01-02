package reforge;

import javax.annotation.Nullable;

import net.minecraft.util.NonNullList;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.inventory.container.INamedContainerProvider;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.container.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.BlockState;

public class ExtremeTableBlockEntity extends TileEntity implements INamedContainerProvider {
    final NonNullList<ItemStack> items = NonNullList.withSize(ExtremeTableMenu.GRID_SIZE * ExtremeTableMenu.GRID_SIZE, ItemStack.EMPTY);
    /** Only one player at a time: two open screens could each take a result for the same ingredients. */
    @Nullable PlayerEntity user;

    public ExtremeTableBlockEntity() {
        super(Reforge.EXTREME_TABLE_ENTITY.get());
    }

    boolean isInUse() {
        return user != null && user.isAlive() && user.containerMenu instanceof ExtremeTableMenu && ((ExtremeTableMenu) user.containerMenu).isFor(this);
    }

    @Override
    public ITextComponent getDisplayName() {
        // Blocks can only tell their own name on the client.
        return new TranslationTextComponent(getBlockState().getBlock().getDescriptionId());
    }

    @Override
    public Container createMenu(int id, PlayerInventory inventory, PlayerEntity player) {
        user = player;
        return new ExtremeTableMenu(id, inventory, this);
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        ItemStackHelper.saveAllItems(tag, items);
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        items.clear();
        ItemStackHelper.loadAllItems(tag, items);
    }
}
