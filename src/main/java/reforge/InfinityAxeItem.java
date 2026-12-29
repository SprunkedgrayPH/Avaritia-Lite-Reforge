package reforge;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import reforge.client.CosmicRenderer;

/** Fells the whole tree when it breaks a log, unless its owner sneaks. */
public class InfinityAxeItem extends AxeItem {
    private static final int MAX_TREE_BLOCKS = 2048;

    public InfinityAxeItem(Properties properties) {
        super(InfinityTier.INSTANCE, 5.0F, -3.0F, properties);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return InfinityTier.INSTANCE.getSpeed();
    }

    @Override
    public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, Player player) {
        if (player.isShiftKeyDown() || !player.level().getBlockState(pos).is(BlockTags.LOGS)) {
            return false;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            AreaMining.mine(stack, pos, findTree(player.level(), pos), serverPlayer);
        }
        return true;
    }

    private static Set<BlockPos> findTree(Level level, BlockPos start) {
        Set<BlockPos> tree = new LinkedHashSet<>(Set.of(start));
        Deque<BlockPos> toVisit = new ArrayDeque<>(tree);
        while (!toVisit.isEmpty()) {
            BlockPos current = toVisit.remove();
            for (BlockPos next : BlockPos.betweenClosed(current.offset(-1, -1, -1), current.offset(1, 1, 1))) {
                if (tree.size() >= MAX_TREE_BLOCKS) {
                    return tree;
                }
                BlockState state = level.getBlockState(next);
                if ((state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)) && tree.add(next.immutable())) {
                    toVisit.add(next.immutable());
                }
            }
        }
        return tree;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(CosmicRenderer.EXTENSIONS);
    }
}
