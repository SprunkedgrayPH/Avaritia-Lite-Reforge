package reforge.test;

import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/** What a hopper can do with a machine. */
final class Automation {
    private final WorldlyContainer machine;

    Automation(WorldlyContainer machine) {
        this.machine = machine;
    }

    ItemStack getStackInSlot(int slot) {
        return machine.getItem(slot);
    }

    /** Returns what did not fit. */
    ItemStack insert(ItemStack stack) {
        return HopperBlockEntity.addItem(null, machine, stack, Direction.UP);
    }

    boolean mayTake(int slot) {
        return machine.canTakeItemThroughFace(slot, machine.getItem(slot), Direction.DOWN);
    }
}
