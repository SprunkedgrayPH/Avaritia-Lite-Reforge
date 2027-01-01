package reforge;

import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.core.component.DataComponents;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Fells the whole tree when it breaks a log, unless its owner sneaks. Sneak + right-click clears all wood and plants around. */
public class InfinityAxeItem extends AxeItem implements AreaMining.Tool {
    private static final int MAX_TREE_BLOCKS = 2048;
    private static final int CLEAR_RANGE = 13;

    public InfinityAxeItem(Properties properties) {
        super(InfinityTier.INSTANCE, properties.component(DataComponents.UNBREAKABLE, new Unbreakable(false)).attributes(createAttributes(InfinityTier.INSTANCE, 5.0F, -3.0F)));
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return InfinityTier.INSTANCE.getSpeed();
    }

    @Override
    public boolean mineArea(ItemStack stack, BlockPos pos, ServerPlayer player) {
        if (player.isShiftKeyDown() || !player.level().getBlockState(pos).is(BlockTags.LOGS)) {
            return false;
        }
        AreaMining.mine(stack, pos, findTree(player.level(), pos), player, state -> true, drop -> false);
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            return InteractionResultHolder.pass(stack);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            clear(stack, serverPlayer);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static void clear(ItemStack stack, ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos center = player.blockPosition();
        Iterable<BlockPos> area = BlockPos.betweenClosed(center.offset(-CLEAR_RANGE, -3, -CLEAR_RANGE),
                center.offset(CLEAR_RANGE - 1, CLEAR_RANGE * 2 - 4, CLEAR_RANGE - 1));
        AreaMining.mine(stack, center, area, player, state -> state.is(AreaMining.AXE_CLEARS), drop -> false);
        for (BlockPos cursor : area) {
            BlockPos pos = cursor.immutable();
            if (AreaMining.mayMine(level, player, pos) && level.getBlockState(pos).is(Blocks.GRASS_BLOCK)
                    && AreaMining.isBreakAllowed(level, player, pos)) {
                level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
            }
        }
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
}
