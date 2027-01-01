package reforge;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.core.HolderLookup;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Swallows one kind of block until it has enough to make a singularity. */
public class CompressorBlockEntity extends MachineBlockEntity {
    /** What has been swallowed so far. Until that becomes a singularity, nothing else is accepted. */
    private ItemStack material = ItemStack.EMPTY;
    private int amount;

    public CompressorBlockEntity(BlockPos pos, BlockState state) {
        super(Reforge.COMPRESSOR_ENTITY.get(), pos, state, 2);
    }

    static Optional<CompressorRecipe> findRecipe(Level level, ItemStack stack) {
        SingleRecipeInput input = new SingleRecipeInput(stack);
        return level instanceof ServerLevel serverLevel
                ? serverLevel.recipeAccess().getRecipeFor(Reforge.COMPRESSING.get(), input, level).map(RecipeHolder::value)
                : CompressorRecipe.onClient.stream().filter(recipe -> recipe.matches(input, level)).findFirst();
    }

    @Override
    protected void tick() {
        ItemStack input = items.getStackInSlot(INPUT);
        ItemStack wanted = material.isEmpty() ? input : material;
        if (wanted.isEmpty()) {
            return;
        }
        findRecipe(level, wanted).ifPresent(recipe -> {
            if (amount < recipe.count() && ItemStack.isSameItemSameComponents(input, wanted)) {
                ItemStack swallowed = items.extractItem(INPUT, recipe.count() - amount, false);
                amount += swallowed.getCount();
                material = swallowed.copyWithCount(1);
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
        return material.isEmpty() ? findRecipe(level, stack).isPresent() : ItemStack.isSameItemSameComponents(stack, material);
    }

    @Override
    protected ContainerData progress() {
        return new MachineMenu.Progress(() -> amount, () -> material.isEmpty() ? 0 : findRecipe(level, material).map(CompressorRecipe::count).orElse(0), () -> material.getItem());
    }

    @Override
    protected void dropContents() {
        super.dropContents();
        // One loose stack may not hold more than the game allows.
        for (int left = amount; left > 0; left -= material.getMaxStackSize()) {
            drop(material.copyWithCount(Math.min(left, material.getMaxStackSize())));
        }
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MachineMenu(Reforge.COMPRESSOR_MENU.get(), id, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Material", material.saveOptional(registries));
        tag.putInt("Amount", amount);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        material = ItemStack.parseOptional(registries, tag.getCompound("Material"));
        amount = material.isEmpty() ? 0 : tag.getInt("Amount");
    }
}
