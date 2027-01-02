package reforge;

import net.minecraft.advancements.Advancement;
import net.minecraft.util.ResourceLocation;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The two advancements that data files can't describe. */
@Mod.EventBusSubscriber(modid = Reforge.MOD_ID)
final class Advancements {
    private Advancements() {
    }

    static void award(PlayerEntity player, String name) {
        if (player instanceof ServerPlayerEntity) {
            ServerPlayerEntity serverPlayer = (ServerPlayerEntity) player;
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
