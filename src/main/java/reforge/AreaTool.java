package reforge;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** A tool that can break many blocks at once. */
interface AreaTool {
    /** Called when the tool is about to break a block. Returns whether it took care of it, and everything around. */
    boolean mineArea(ItemStack stack, BlockPos pos, ServerPlayer player);
}
