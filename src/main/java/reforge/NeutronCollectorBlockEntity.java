package reforge;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.container.Container;
import net.minecraft.util.IIntArray;
import net.minecraft.item.ItemStack;

/** Makes a Pile of Neutrons out of nothing every few minutes, or seconds in the lite mode. */
public class NeutronCollectorBlockEntity extends MachineBlockEntity {
    private int ticks;

    public NeutronCollectorBlockEntity() {
        super(Reforge.NEUTRON_COLLECTOR_ENTITY.get(), 1);
    }

    @Override
    protected void work() {
        int needed = Grind.current().ticksPerPile;
        if (ticks < needed) {
            ticks++;
        }
        if (ticks >= needed && output(new ItemStack(Reforge.NEUTRON_PILE.get()))) {
            ticks = 0;
        }
    }

    @Override
    protected boolean accepts(ItemStack stack) {
        return false;
    }

    @Override
    protected IIntArray progress() {
        return new MachineMenu.Progress(() -> ticks, () -> Grind.current().ticksPerPile, Reforge.NEUTRON_PILE);
    }

    @Override
    public Container createMenu(int id, PlayerInventory inventory, PlayerEntity player) {
        return new MachineMenu(Reforge.NEUTRON_COLLECTOR_MENU.get(), id, inventory, this);
    }
}
