package reforge;

import net.minecraft.util.math.vector.Vector3d;
import javax.annotation.Nullable;

import net.minecraft.util.NonNullList;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.IInventory;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.inventory.container.WorkbenchContainer;
import net.minecraft.inventory.CraftResultInventory;
import net.minecraft.inventory.container.CraftingResultSlot;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipeType;
import net.minecraft.world.World;

public class ExtremeTableMenu extends Container {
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

    private final CraftingInventory grid;
    private final CraftResultInventory result = new CraftResultInventory();
    private final PlayerEntity player;
    @Nullable private final ExtremeTableBlockEntity table;

    /** Client side: the server fills in the slots. */
    public ExtremeTableMenu(int id, PlayerInventory inventory) {
        this(id, inventory, null);
    }

    public ExtremeTableMenu(int id, PlayerInventory inventory, @Nullable ExtremeTableBlockEntity table) {
        super(Reforge.EXTREME_TABLE_MENU.get(), id);
        this.table = table;
        this.player = inventory.player;
        NonNullList<ItemStack> items = table != null ? table.items : NonNullList.withSize(GRID_SIZE * GRID_SIZE, ItemStack.EMPTY);
        this.grid = new CraftingGrid(this, GRID_SIZE, GRID_SIZE, items);

        addSlot(new CraftingResultSlot(player, grid, result, 0, RESULT_X, RESULT_Y));
        for (int row = 0; row < GRID_SIZE; row++) {
            for (int column = 0; column < GRID_SIZE; column++) {
                addSlot(new Slot(grid, column + row * GRID_SIZE, GRID_X + column * SLOT, GRID_Y + row * SLOT));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + column + row * 9, INVENTORY_X + column * SLOT, INVENTORY_Y + row * SLOT));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, INVENTORY_X + column * SLOT, INVENTORY_Y + 58));
        }
        // Not slotsChanged: the client doesn't know this screen yet, so the result can't be sent on its own.
        if (table != null && player instanceof ServerPlayerEntity) {
            ServerPlayerEntity serverPlayer = (ServerPlayerEntity) player;
            World level = player.level;
            level.getRecipeManager().getRecipeFor(IRecipeType.CRAFTING, grid, level)
                    .filter(recipe -> result.setRecipeUsed(level, serverPlayer, recipe))
                    .map(recipe -> recipe.assemble(grid))
                    .ifPresent(stack -> result.setItem(0, stack));
        }
    }

    boolean isFor(ExtremeTableBlockEntity other) {
        return table == other;
    }

    @Override
    public void slotsChanged(IInventory container) {
        if (table != null) {
            table.setChanged();
            CraftingResult.update(this, player, grid, result);
        }
    }

    @Override
    public boolean stillValid(PlayerEntity player) {
        return table == null || !table.isRemoved() && player.distanceToSqr(Vector3d.atCenterOf(table.getBlockPos())) <= 64.0;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != result && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public ItemStack quickMoveStack(PlayerEntity player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved;
        if (index == 0) {
            stack.getItem().onCraftedBy(stack, player.level, player);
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
            slot.set(ItemStack.EMPTY);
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
    private abstract static class CraftingResult extends WorkbenchContainer {
        private CraftingResult(int id, PlayerInventory inventory) {
            super(id, inventory);
        }

        static void update(Container menu, PlayerEntity player, CraftingInventory grid, CraftResultInventory result) {
            slotChangedCraftingGrid(menu.containerId, player.level, player, grid, result);
        }
    }
}
