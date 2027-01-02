package reforge;

import java.util.List;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** The World Breaker gets four times as much from ores, on top of its Fortune. Blocks that drop as blocks are not multiplied. */
public final class WorldBreakerLuck {
    private static final int MULTIPLIER = 4;

    private WorldBreakerLuck() {
    }

    public static void apply(BlockState state, ItemStack tool, List<ItemStack> drops) {
        if (!(tool.getItem() instanceof InfinityPickaxeItem) || !state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            return;
        }
        for (ItemStack drop : drops) {
            // Redstone dust counts as a block item too, because it can be placed, but it has a name of its own.
            boolean isBlock = drop.getItem() instanceof BlockItem item && item.getDescriptionId().equals(item.getBlock().getDescriptionId());
            if (!isBlock && !drop.is(state.getBlock().asItem())) {
                drop.setCount(Math.max(drop.getCount(), Math.min(drop.getCount() * MULTIPLIER, drop.getMaxStackSize())));
            }
        }
    }
}
