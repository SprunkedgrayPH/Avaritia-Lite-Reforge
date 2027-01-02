package reforge;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** This version has no fireproof items, so the precious ones can't be destroyed at all when dropped, as in the original. */
@Mod.EventBusSubscriber(modid = Reforge.MOD_ID)
public final class Fireproof {
    private Fireproof() {
    }

    @SubscribeEvent
    public static void onDropped(EntityJoinWorldEvent event) {
        if (event.getEntity() instanceof ItemEntity && isPrecious(((ItemEntity) event.getEntity()).getItem())) {
            event.getEntity().setInvulnerable(true);
        }
    }

    private static boolean isPrecious(ItemStack stack) {
        return stack.getRarity() == Reforge.COSMIC || stack.getItem() == Reforge.PET_BLACK_HOLE.get() || stack.getItem() == Reforge.MATTER_CLUSTER.get();
    }
}
