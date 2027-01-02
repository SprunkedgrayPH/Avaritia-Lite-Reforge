package reforge;

import com.google.common.collect.ImmutableSet;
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
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;

/** Fells the whole tree when it breaks a log, unless its owner sneaks. Sneak + right-click clears all wood and plants around. */
public class InfinityAxeItem extends AxeItem {
    private static final int MAX_TREE_BLOCKS = 2048;
    private static final int CLEAR_RANGE = 13;

    public InfinityAxeItem(Properties properties) {
        super(InfinityTier.INSTANCE, 5.0F, -3.0F, properties);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return InfinityTier.INSTANCE.getSpeed();
    }

    @Override
    public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, Player player) {
        if (player.isSneaking() || !player.level.getBlockState(pos).is(BlockTags.LOGS)) {
            return false;
        }
        if (player instanceof ServerPlayer) {
            ServerPlayer serverPlayer = (ServerPlayer) player;
            AreaMining.mine(stack, pos, findTree(player.level, pos), serverPlayer, state -> true, drop -> false);
        }
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isSneaking()) {
            return new InteractionResultHolder<>(InteractionResult.PASS, stack);
        }
        if (player instanceof ServerPlayer) {
            ServerPlayer serverPlayer = (ServerPlayer) player;
            clear(stack, serverPlayer);
        }
        return new InteractionResultHolder<>(InteractionResult.SUCCESS, stack);
    }

    private static void clear(ItemStack stack, ServerPlayer player) {
        ServerLevel level = player.getLevel();
        BlockPos center = new BlockPos(player);
        Iterable<BlockPos> area = BlockPos.betweenClosed(center.offset(-CLEAR_RANGE, -3, -CLEAR_RANGE),
                center.offset(CLEAR_RANGE - 1, CLEAR_RANGE * 2 - 4, CLEAR_RANGE - 1));
        AreaMining.mine(stack, center, area, player, AreaMining::isClearedByAxe, drop -> false);
        for (BlockPos cursor : area) {
            BlockPos pos = cursor.immutable();
            if (AreaMining.mayMine(level, player, pos) && level.getBlockState(pos).getBlock() == Blocks.GRASS_BLOCK
                    && ForgeHooks.onBlockBreakEvent(level, player.gameMode.getGameModeForPlayer(), player, pos) != -1) {
                level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
            }
        }
    }

    private static Set<BlockPos> findTree(Level level, BlockPos start) {
        Set<BlockPos> tree = new LinkedHashSet<>(ImmutableSet.of(start));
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
