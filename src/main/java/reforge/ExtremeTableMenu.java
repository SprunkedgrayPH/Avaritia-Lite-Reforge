package reforge;

import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class ExtremeTableMenu extends AbstractContainerMenu {
    public static final int GRID_SIZE = 9;
    // Minecraft only promises 240 pixels of height. The 256 pixel window then loses its frame, but no slots.
    public static final int SLOT = 18;
    public static final int GRID_X = 12;
    public static final int GRID_Y = 8;
    public static final int RESULT_X = 210;
    public static final int RESULT_Y = 80;
    public static final int INVENTORY_X = 39;
    public static final int INVENTORY_Y = 174;

    private static final int GRID_END = 1 + GRID_SIZE * GRID_SIZE;
    private static final int INVENTORY_END = GRID_END + 36;

    private final CraftingContainer grid;
    private final ResultContainer result = new ResultContainer();
    private final Player player;
    @Nullable private final ExtremeTableBlockEntity table;

    /** Client side: the server fills in the slots. */
    public ExtremeTableMenu(int id, Inventory inventory) {
        this(id, inventory, null);
    }

    public ExtremeTableMenu(int id, Inventory inventory, @Nullable ExtremeTableBlockEntity table) {
        super(Reforge.EXTREME_TABLE_MENU.get(), id);
        this.table = table;
        this.player = inventory.player;
        NonNullList<ItemStack> items = table != null ? table.items : NonNullList.withSize(GRID_SIZE * GRID_SIZE, ItemStack.EMPTY);
        this.grid = new TransientCraftingContainer(this, GRID_SIZE, GRID_SIZE, items);

        addSlot(new ResultSlot(player, grid, result, 0, RESULT_X, RESULT_Y));
        for (int row = 0; row < GRID_SIZE; row++) {
            for (int column = 0; column < GRID_SIZE; column++) {
                addSlot(new Slot(grid, column + row * GRID_SIZE, GRID_X + column * SLOT, GRID_Y + row * SLOT, Slot.Section.CONTAINER));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + column + row * 9, INVENTORY_X + column * SLOT, INVENTORY_Y + row * SLOT, Slot.Section.INVENTORY));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, INVENTORY_X + column * SLOT, INVENTORY_Y + 58, Slot.Section.HOTBAR));
        }
        // Not slotsChanged: the client doesn't know this screen yet, so the result can't be sent on its own.
        if (table != null && player instanceof ServerPlayer serverPlayer) {
            ServerLevel level = serverPlayer.level();
            level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid.asCraftInput(), level)
                    .filter(recipe -> result.setRecipeUsed(serverPlayer, recipe))
                    .map(recipe -> recipe.value().assemble(grid.asCraftInput()))
                    .filter(stack -> stack.isItemEnabled(level.enabledFeatures()))
                    .ifPresent(stack -> result.setItem(0, stack));
        }
    }

    boolean isFor(ExtremeTableBlockEntity other) {
        return table == other;
    }

    @Override
    public void slotsChanged(Container container) {
        if (table != null) {
            table.setChanged();
            CraftingResult.update(this, player, grid, result);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return table == null || !table.isRemoved() && player.distanceToSqr(Vec3.atCenterOf(table.getBlockPos())) <= 64.0;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != result && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved;
        if (index == 0) {
            stack.getItem().onCraftedBy(stack, player);
            moved = moveItemStackTo(stack, GRID_END, INVENTORY_END, true);
            slot.onQuickCraft(stack, original);
        } else if (index < GRID_END) {
            moved = moveItemStackTo(stack, GRID_END, INVENTORY_END, false);
        } else {
            moved = moveItemStackTo(stack, 1, GRID_END, false);
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return original;
    }

    /** Borrows the vanilla table's result logic, which only its subclasses can call. */
    private abstract static class CraftingResult extends CraftingMenu {
        private CraftingResult(int id, Inventory inventory) {
            super(id, inventory);
        }

        static void update(AbstractContainerMenu menu, Player player, CraftingContainer grid, ResultContainer result) {
            if (player.level() instanceof ServerLevel level) {
                slotChangedCraftingGrid(menu, level, player, grid, result, null);
            }
        }
    }
}
