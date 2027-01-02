package reforge;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;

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
    protected ContainerData progress() {
        return new MachineMenu.Progress(() -> ticks, () -> Grind.current().ticksPerPile, Reforge.NEUTRON_PILE);
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MachineMenu(Reforge.NEUTRON_COLLECTOR_MENU.get(), id, inventory, this);
    }
}
