package reforge;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** The two advancements that data files can't describe. */
@EventBusSubscriber(modid = Reforge.MOD_ID)
final class Advancements {
    private Advancements() {
    }

    static void award(Player player, String name) {
        if (player instanceof ServerPlayer serverPlayer) {
            AdvancementHolder advancement = serverPlayer.level().getServer().getAdvancements().get(Identifier.fromNamespaceAndPath(Reforge.MOD_ID, name));
            if (advancement != null) {
                serverPlayer.getAdvancements().award(advancement, "done");
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BreakBlockEvent event) {
        if (event.getState().is(Reforge.EXTREME_CRAFTING_TABLE.get())) {
            award(event.getPlayer(), "dire_uncrafting");
        }
    }
}
