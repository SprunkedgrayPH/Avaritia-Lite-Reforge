package reforge;

import net.minecraft.util.math.vector.Vector3d;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.container.Container;
import net.minecraft.util.IIntArray;
import net.minecraft.inventory.container.ContainerType;
import net.minecraft.util.IntArray;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

public class MachineMenu extends Container {
    private final int machineSlots;
    private final IIntArray progress;
    @Nullable private final MachineBlockEntity machine;

    public MachineMenu(ContainerType<?> type, int id, PlayerInventory inventory, MachineBlockEntity machine) {
        this(type, id, inventory, machine, machine.items, machine.progress());
    }

    private MachineMenu(ContainerType<?> type, int id, PlayerInventory inventory, @Nullable MachineBlockEntity machine, ItemStackHandler items, IIntArray progress) {
        super(type, id);
        this.machine = machine;
        this.machineSlots = items.getSlots();
        this.progress = progress;

        addSlot(new SlotItemHandler(items, MachineBlockEntity.OUTPUT, hasInput() ? 116 : 80, hasInput() ? 27 : 35));
        if (hasInput()) {
            addSlot(new SlotItemHandler(items, MachineBlockEntity.INPUT, 56, 27));
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + column + row * 9, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 142));
        }
        addDataSlots(progress);
    }

    /** Client side: the server fills in the slots. */
    static MachineMenu onClient(ContainerType<?> type, int id, PlayerInventory inventory, int slots) {
        return new MachineMenu(type, id, inventory, null, new ItemStackHandler(slots) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return slot == MachineBlockEntity.INPUT && CompressorBlockEntity.findRecipe(inventory.player.level, stack).isPresent();
            }
        }, new IntArray(3));
    }

    public boolean hasInput() {
        return machineSlots > 1;
    }

    public int done() {
        return progress.get(0);
    }

    public int needed() {
        return progress.get(1);
    }

    /** What the machine is working on. */
    public Item material() {
        return Item.byId(progress.get(2) & 0xFFFF);
    }

    @Override
    public boolean stillValid(PlayerEntity player) {
        return machine == null || !machine.isRemoved() && player.distanceToSqr(Vector3d.atCenterOf(machine.getBlockPos())) <= 64.0;
    }

    @Override
    public ItemStack quickMoveStack(PlayerEntity player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem().copy();
        ItemStack original = stack.copy();
        boolean moved = index < machineSlots
                ? moveItemStackTo(stack, machineSlots, slots.size(), true)
                : hasInput() && moveItemStackTo(stack, MachineBlockEntity.INPUT, MachineBlockEntity.INPUT + 1, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        slot.set(stack);
        slot.onTake(player, stack);
        return original;
    }

    /** Reads straight from the machine. The client never writes to it. */
    static class Progress implements IIntArray {
        private final IntSupplier done;
        private final IntSupplier needed;
        private final Supplier<Item> material;

        Progress(IntSupplier done, IntSupplier needed, Supplier<Item> material) {
            this.done = done;
            this.needed = needed;
            this.material = material;
        }

        @Override
        public int get(int index) {
            switch (index) {
                case 0:
                    return done.getAsInt();
                case 1:
                    return needed.getAsInt();
                default:
                    return Item.getId(material.get());
            }
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 3;
        }
    }
}
