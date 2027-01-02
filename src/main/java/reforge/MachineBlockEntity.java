package reforge;

import net.minecraft.tileentity.ITickableTileEntity;
import net.minecraftforge.items.ItemHandlerHelper;
import javax.annotation.Nullable;

import net.minecraft.util.Direction;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.inventory.container.INamedContainerProvider;
import net.minecraft.util.IIntArray;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.block.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.CombinedInvWrapper;

/** A machine with an output slot and maybe an input slot. Hoppers fill the input and empty the output. */
public abstract class MachineBlockEntity extends TileEntity implements INamedContainerProvider, ITickableTileEntity {
    public static final int OUTPUT = 0;
    public static final int INPUT = 1;

    final ItemStackHandler items;
    private final LazyOptional<IItemHandler> automation;

    protected MachineBlockEntity(TileEntityType<?> type, int slots) {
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
    protected abstract IIntArray progress();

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
        InventoryHelper.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
    }

    @Override
    public ITextComponent getDisplayName() {
        // Blocks can only tell their own name on the client.
        return new TranslationTextComponent(getBlockState().getBlock().getDescriptionId());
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
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        tag.put("Items", items.serializeNBT());
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        items.deserializeNBT(tag.getCompound("Items"));
    }
}
