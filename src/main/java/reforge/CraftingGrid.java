package reforge;

import net.minecraft.util.NonNullList;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.item.crafting.RecipeItemHelper;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.ItemStack;

/** A crafting grid that keeps its items in a list it is given. This version's own grid always makes a new one. */
class CraftingGrid extends CraftingInventory {
    private final NonNullList<ItemStack> items;
    private final Container menu;

    CraftingGrid(Container menu, int width, int height, NonNullList<ItemStack> items) {
        super(menu, width, height);
        this.menu = menu;
        this.items = items;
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
        return slot < 0 || slot >= items.size() ? ItemStack.EMPTY : items.get(slot);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ItemStackHelper.takeItem(items, slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack removed = ItemStackHelper.removeItem(items, slot, amount);
        if (!removed.isEmpty()) {
            menu.slotsChanged(this);
        }
        return removed;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        menu.slotsChanged(this);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    public void fillStackedContents(RecipeItemHelper contents) {
        items.forEach(contents::accountSimpleStack);
    }
}
