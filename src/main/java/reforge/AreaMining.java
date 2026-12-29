package reforge;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.ForgeHooks;

/** Mines many blocks at once and packs the drops into a Matter Cluster. */
final class AreaMining {
    private static final int AREA_RADIUS = 4;

    static void mineCube(ItemStack tool, BlockPos center, ServerPlayer player) {
        mine(tool, center, BlockPos.betweenClosed(center.offset(-AREA_RADIUS, -AREA_RADIUS, -AREA_RADIUS),
                center.offset(AREA_RADIUS, AREA_RADIUS, AREA_RADIUS)), player);
    }

    static boolean isUnbreakable(Level level, BlockPos pos, BlockState state) {
        return state.getDestroySpeed(level, pos) < 0.0F;
    }

    static void mine(ItemStack tool, BlockPos center, Iterable<BlockPos> positions, ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        List<ItemStack> drops = new ArrayList<>();
        int totalExperience = 0;
        for (BlockPos pos : positions) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.getBlock() instanceof LiquidBlock || state.getBlock() instanceof GameMasterBlock
                    || !level.mayInteract(player, pos)
                    || player.blockActionRestricted(level, pos, player.gameMode.getGameModeForPlayer())) {
                continue;
            }
            // Firing the break event per block lets land-claim mods protect their area.
            int experience = ForgeHooks.onBlockBreakEvent(level, player.gameMode.getGameModeForPlayer(), player, pos);
            if (experience == -1) {
                continue;
            }
            BlockEntity blockEntity = level.getBlockEntity(pos);
            boolean unbreakable = isUnbreakable(level, pos, state);
            if (!state.onDestroyedByPlayer(level, pos, player, !player.isCreative(), level.getFluidState(pos))) {
                continue;
            }
            state.getBlock().destroy(level, pos, state);
            if (!player.isCreative()) {
                drops.addAll(Block.getDrops(state, level, pos, blockEntity, player, tool));
                if (unbreakable) {
                    drops.add(new ItemStack(state.getBlock()));
                }
                totalExperience += experience;
            }
        }

        // Chest contents and torches knocked off walls spawn as loose items, so sweep those up too.
        for (ItemEntity loose : level.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(AREA_RADIUS + 1), item -> item.tickCount == 0)) {
            drops.add(loose.getItem().copy());
            loose.discard();
        }
        for (ItemStack cluster : MatterClusterItem.bundle(drops)) {
            Block.popResource(level, center, cluster);
        }
        if (totalExperience > 0) {
            level.getBlockState(center).getBlock().popExperience(level, center, totalExperience);
        }
    }
}
