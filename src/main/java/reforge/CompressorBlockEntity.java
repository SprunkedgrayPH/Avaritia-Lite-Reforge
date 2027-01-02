package reforge;

import net.minecraftforge.items.ItemHandlerHelper;
import java.util.Optional;

import net.minecraft.nbt.CompoundNBT;
import net.minecraft.inventory.Inventory;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.container.Container;
import net.minecraft.util.IIntArray;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.block.BlockState;

/** Swallows one kind of block until it has enough to make a singularity. */
public class CompressorBlockEntity extends MachineBlockEntity {
    /** What has been swallowed so far. Until that becomes a singularity, nothing else is accepted. */
    private ItemStack material = ItemStack.EMPTY;
    private int amount;

    public CompressorBlockEntity() {
        super(Reforge.COMPRESSOR_ENTITY.get(), 2);
    }

    static Optional<CompressorRecipe> findRecipe(World level, ItemStack stack) {
        return level.getRecipeManager().getRecipeFor(Reforge.COMPRESSING.get(), new Inventory(stack), level);
    }

    @Override
    protected void work() {
        ItemStack input = items.getStackInSlot(INPUT);
        ItemStack wanted = material.isEmpty() ? input : material;
        if (wanted.isEmpty()) {
            return;
        }
        findRecipe(level, wanted).ifPresent(recipe -> {
            if (amount < recipe.count() && ItemHandlerHelper.canItemStacksStack(input, wanted)) {
                ItemStack swallowed = items.extractItem(INPUT, recipe.count() - amount, false);
                amount += swallowed.getCount();
                material = ItemHandlerHelper.copyStackWithSize(swallowed, 1);
            }
            if (amount >= recipe.count() && output(recipe.result())) {
                amount -= recipe.count();
                if (amount == 0) {
                    material = ItemStack.EMPTY;
                }
            }
        });
    }

    @Override
    protected boolean accepts(ItemStack stack) {
        return material.isEmpty() ? findRecipe(level, stack).isPresent() : ItemHandlerHelper.canItemStacksStack(stack, material);
    }

    @Override
    protected IIntArray progress() {
        return new MachineMenu.Progress(() -> amount, () -> material.isEmpty() ? 0 : findRecipe(level, material).map(CompressorRecipe::count).orElse(0), () -> material.getItem());
    }

    @Override
    protected void dropContents() {
        super.dropContents();
        // One loose stack may not hold more than the game allows.
        for (int left = amount; left > 0; left -= material.getMaxStackSize()) {
            drop(ItemHandlerHelper.copyStackWithSize(material, Math.min(left, material.getMaxStackSize())));
        }
    }

    @Override
    public Container createMenu(int id, PlayerInventory inventory, PlayerEntity player) {
        return new MachineMenu(Reforge.COMPRESSOR_MENU.get(), id, inventory, this);
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        tag.put("Material", material.save(new CompoundNBT()));
        tag.putInt("Amount", amount);
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        material = ItemStack.of(tag.getCompound("Material"));
        amount = material.isEmpty() ? 0 : tag.getInt("Amount");
    }
}
