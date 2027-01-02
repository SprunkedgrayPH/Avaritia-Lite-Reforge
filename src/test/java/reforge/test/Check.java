package reforge.test;

import net.minecraft.core.Registry;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

final class Check {
    private Check() {
    }

    static void that(boolean condition, String failure) {
        if (!condition) {
            throw new AssertionError(failure);
        }
    }

    /** What an ingredient accepts. The game's own list is missing on dedicated servers. */
    static ItemStack[] options(Ingredient ingredient) {
        return Registry.ITEM.stream().map(ItemStack::new).filter(ingredient).toArray(ItemStack[]::new);
    }
}
