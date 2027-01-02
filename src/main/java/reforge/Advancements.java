package reforge;

import net.minecraft.advancements.Advancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The two advancements that data files can't describe. */
@Mod.EventBusSubscriber(modid = Reforge.MOD_ID)
final class Advancements {
    private Advancements() {
    }

    static void award(Player player, String name) {
        if (player instanceof ServerPlayer) {
            ServerPlayer serverPlayer = (ServerPlayer) player;
            Advancement advancement = serverPlayer.server.getAdvancements().getAdvancement(new ResourceLocation(Reforge.MOD_ID, name));
            if (advancement != null) {
                serverPlayer.getAdvancements().award(advancement, "done");
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getState().getBlock() == Reforge.EXTREME_CRAFTING_TABLE.get()) {
            award(event.getPlayer(), "dire_uncrafting");
        }
    }
}
