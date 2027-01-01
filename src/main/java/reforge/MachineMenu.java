package reforge;

import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.item.ResourceHandlerSlot;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class MachineMenu extends AbstractContainerMenu {
    private final int machineSlots;
    private final ContainerData progress;
    @Nullable private final MachineBlockEntity machine;

    public MachineMenu(MenuType<?> type, int id, Inventory inventory, MachineBlockEntity machine) {
        this(type, id, inventory, machine, machine.items, machine.progress());
    }

    private MachineMenu(MenuType<?> type, int id, Inventory inventory, @Nullable MachineBlockEntity machine, ItemStacksResourceHandler items, ContainerData progress) {
        super(type, id);
        this.machine = machine;
        this.machineSlots = items.size();
        this.progress = progress;

        addSlot(new ResourceHandlerSlot(items, items::set, MachineBlockEntity.OUTPUT, hasInput() ? 116 : 80, hasInput() ? 27 : 35, Slot.Section.RESULT));
        if (hasInput()) {
            addSlot(new ResourceHandlerSlot(items, items::set, MachineBlockEntity.INPUT, 56, 27, Slot.Section.INPUT));
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + column + row * 9, 8 + column * 18, 84 + row * 18, Slot.Section.INVENTORY));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 142, Slot.Section.HOTBAR));
        }
        addDataSlots(progress);
    }

    /** Client side: the server fills in the slots. */
    static MachineMenu onClient(MenuType<?> type, int id, Inventory inventory, int slots) {
        return new MachineMenu(type, id, inventory, null, new ItemStacksResourceHandler(slots) {
            @Override
            public boolean isValid(int slot, ItemResource resource) {
                return slot == MachineBlockEntity.INPUT && CompressorBlockEntity.findRecipe(inventory.player.level(), resource.toStack()).isPresent();
            }
        }, new SimpleContainerData(3));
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
    public boolean stillValid(Player player) {
        return machine == null || !machine.isRemoved() && player.distanceToSqr(Vec3.atCenterOf(machine.getBlockPos())) <= 64.0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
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
    record Progress(IntSupplier done, IntSupplier needed, Supplier<Item> material) implements ContainerData {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> done.getAsInt();
                case 1 -> needed.getAsInt();
                default -> Item.getId(material.get());
            };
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
