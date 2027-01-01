package reforge;


import net.minecraft.core.HolderLookup;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.CombinedInvWrapper;

/** A machine with an output slot and maybe an input slot. Hoppers fill the input and empty the output. */
public abstract class MachineBlockEntity extends BlockEntity implements MenuProvider {
    public static final int OUTPUT = 0;
    public static final int INPUT = 1;

    final ItemStackHandler items;
    /** What hoppers and pipes may use. */
    final IItemHandler automation;

    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots) {
        super(type, pos, state);
        items = new ItemStackHandler(slots) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return slot == INPUT && accepts(stack);
            }

            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
            }
        };
        automation = new CombinedInvWrapper(items) {
            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return slot == OUTPUT ? super.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
            }
        };
    }

    protected abstract void tick();

    protected abstract boolean accepts(ItemStack stack);

    /** How far along the machine is, then how far it has to go. */
    protected abstract ContainerData progress();

    /** Adds to the output slot, or changes nothing if it doesn't fit. */
    protected boolean output(ItemStack result) {
        ItemStack current = items.getStackInSlot(OUTPUT);
        if (!current.isEmpty() && (!ItemStack.isSameItemSameComponents(current, result) || current.getCount() + result.getCount() > current.getMaxStackSize())) {
            return false;
        }
        items.setStackInSlot(OUTPUT, result.copyWithCount(current.getCount() + result.getCount()));
        return true;
    }

    protected void dropContents() {
        for (int slot = 0; slot < items.getSlots(); slot++) {
            drop(items.getStackInSlot(slot));
        }
    }

    protected void drop(ItemStack stack) {
        Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
    }
}
