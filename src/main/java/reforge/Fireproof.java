package reforge;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** This version has no fireproof items, so the precious ones can't be destroyed at all when dropped, as in the original. */
final class Fireproof {
    private Fireproof() {
    }

    static void onLoad(Entity entity, Level level) {
        if (entity instanceof ItemEntity && isPrecious(((ItemEntity) entity).getItem())) {
            entity.setInvulnerable(true);
        }
    }

    private static boolean isPrecious(ItemStack stack) {
        return Reforge.isCosmic(stack) || stack.getItem() == Reforge.PET_BLACK_HOLE.get() || stack.getItem() == Reforge.MATTER_CLUSTER.get();
    }
}
