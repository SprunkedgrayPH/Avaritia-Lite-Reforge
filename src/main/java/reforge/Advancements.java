package reforge;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** The two advancements that data files can't describe. */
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

    static void onBreak(Level level, Player player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        if (state.getBlock() == Reforge.EXTREME_CRAFTING_TABLE.get()) {
            award(player, "dire_uncrafting");
        }
    }
}
