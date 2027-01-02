package reforge;

import net.minecraft.network.chat.TranslatableComponent;
import java.util.stream.IntStream;

import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.TickableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A machine with an output slot and maybe an input slot. Hoppers fill the input and empty the output. */
public abstract class MachineBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider, TickableBlockEntity {
    public static final int OUTPUT = 0;
    public static final int INPUT = 1;

    final NonNullList<ItemStack> items;

    protected MachineBlockEntity(BlockEntityType<?> type, int slots) {
        super(type);
        items = NonNullList.withSize(slots, ItemStack.EMPTY);
    }

    protected abstract void work();

    @Override
    public void tick() {
        if (!level.isClientSide) {
            work();
        }
    }

    protected abstract boolean accepts(ItemStack stack);

    /** How far along the machine is, then how far it has to go. */
    protected abstract ContainerData progress();

    /** Adds to the output slot, or changes nothing if it doesn't fit. */
    protected boolean output(ItemStack result) {
        ItemStack current = getItem(OUTPUT);
        if (!current.isEmpty() && (!Reforge.isSame(current, result) || current.getCount() + result.getCount() > current.getMaxStackSize())) {
            return false;
        }
        setItem(OUTPUT, Reforge.copyWithCount(result, current.getCount() + result.getCount()));
        return true;
    }

    protected void dropContents() {
        items.forEach(this::drop);
    }

    protected void drop(ItemStack stack) {
        Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
    }

    @Override
    public Component getDisplayName() {
        // Blocks can only tell their own name on the client.
        return new TranslatableComponent(getBlockState().getBlock().getDescriptionId());
    }

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        setChanged();
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack removed = ContainerHelper.removeItem(items, slot, amount);
        setChanged();
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    public boolean stillValid(Player player) {
        return !isRemoved() && player.distanceToSqr(Vec3.atCenterOf(getBlockPos())) <= 64.0;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == INPUT && accepts(stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return IntStream.range(0, items.size()).toArray();
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == OUTPUT;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        super.save(tag);
        ContainerHelper.saveAllItems(tag, items);
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundTag tag) {
        super.load(state, tag);
        items.clear();
        ContainerHelper.loadAllItems(tag, items);
    }
}
