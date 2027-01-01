package reforge;


import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.DelegatingResourceHandler;
import net.minecraft.world.ContainerHelper;
import net.minecraft.core.NonNullList;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** A machine with an output slot and maybe an input slot. Hoppers fill the input and empty the output. */
public abstract class MachineBlockEntity extends BlockEntity implements MenuProvider {
    public static final int OUTPUT = 0;
    public static final int INPUT = 1;

    final ItemStacksResourceHandler items;
    /** What hoppers and pipes may use. */
    final ResourceHandler<ItemResource> automation;

    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots) {
        super(type, pos, state);
        items = new ItemStacksResourceHandler(slots) {
            @Override
            public boolean isValid(int slot, ItemResource resource) {
                return slot == INPUT && accepts(resource.toStack());
            }

            @Override
            protected void onContentsChanged(int slot, ItemStack previous) {
                setChanged();
            }
        };
        automation = new DelegatingResourceHandler<>(items) {
            @Override
            public int extract(int slot, ItemResource resource, int amount, TransactionContext transaction) {
                return slot == OUTPUT ? super.extract(slot, resource, amount, transaction) : 0;
            }

            @Override
            public int extract(ItemResource resource, int amount, TransactionContext transaction) {
                return extract(OUTPUT, resource, amount, transaction);
            }
        };
    }

    protected abstract void tick();

    protected abstract boolean accepts(ItemStack stack);

    /** How far along the machine is, then how far it has to go. */
    protected abstract ContainerData progress();

    /** Adds to the output slot, or changes nothing if it doesn't fit. */
    protected boolean output(ItemStack result) {
        ItemStack current = ItemUtil.getStack(items, OUTPUT);
        if (!current.isEmpty() && (!ItemStack.isSameItemSameComponents(current, result) || current.getCount() + result.getCount() > current.getMaxStackSize())) {
            return false;
        }
        items.set(OUTPUT, ItemResource.of(result), current.getCount() + result.getCount());
        return true;
    }

    protected void dropContents() {
        items.copyToList().forEach(this::drop);
    }

    protected void drop(ItemStack stack) {
        Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        dropContents();
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output.child("Items"), items.copyToList());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        NonNullList<ItemStack> saved = NonNullList.withSize(items.size(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input.childOrEmpty("Items"), saved);
        for (int slot = 0; slot < saved.size(); slot++) {
            items.set(slot, ItemResource.of(saved.get(slot)), saved.get(slot).getCount());
        }
    }
}
