package reforge;

import net.minecraft.world.level.block.entity.TickableBlockEntity;
import net.minecraftforge.items.ItemHandlerHelper;
import javax.annotation.Nullable;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.CombinedInvWrapper;

/** A machine with an output slot and maybe an input slot. Hoppers fill the input and empty the output. */
public abstract class MachineBlockEntity extends BlockEntity implements MenuProvider, TickableBlockEntity {
    public static final int OUTPUT = 0;
    public static final int INPUT = 1;

    final ItemStackHandler items;
    private final LazyOptional<IItemHandler> automation;

    protected MachineBlockEntity(BlockEntityType<?> type, int slots) {
        super(type);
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
        automation = LazyOptional.of(() -> new CombinedInvWrapper(items) {
            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return slot == OUTPUT ? super.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
            }
        });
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
        ItemStack current = items.getStackInSlot(OUTPUT);
        if (!current.isEmpty() && (!ItemHandlerHelper.canItemStacksStack(current, result) || current.getCount() + result.getCount() > current.getMaxStackSize())) {
            return false;
        }
        items.setStackInSlot(OUTPUT, ItemHandlerHelper.copyStackWithSize(result, current.getCount() + result.getCount()));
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
        // Blocks can only tell their own name on the client.
        return new TranslatableComponent(getBlockState().getBlock().getDescriptionId());
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        return !isRemoved() && capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? automation.cast() : super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        automation.invalidate();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        super.save(tag);
        tag.put("Items", items.serializeNBT());
        return tag;
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.deserializeNBT(tag.getCompound("Items"));
    }
}
