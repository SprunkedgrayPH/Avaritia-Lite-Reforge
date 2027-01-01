package reforge;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Mines many blocks at once and packs the drops into a Matter Cluster. */
@EventBusSubscriber(modid = Reforge.MOD_ID)
final class AreaMining {
    /** A tool that can break more than the block it hits. */
    interface Tool {
        /** Returns whether it did, or false to break just the one block as usual. */
        boolean mineArea(ItemStack stack, BlockPos pos, ServerPlayer player);
    }


    /** Stone, soil, metal, glass and ice: what the original's area modes dig. Wood and chests stay. */
    static final TagKey<Block> AREA_MINEABLE = blockTag("area_mineable");
    /** The stone a Planet Eater digs through, although a shovel can't harvest it. */
    static final TagKey<Block> RUBBLE = blockTag("planet_eater_rubble");
    /** What a Planet Eater throws away. */
    static final TagKey<Item> TRASH = ItemTags.create(ResourceLocation.fromNamespaceAndPath(Reforge.MOD_ID, "planet_eater_trash"));
    static final TagKey<Block> AXE_CLEARS = blockTag("natures_ruin_clears");

    private static final int RANGE = 8;

    /** While asking, a break event is only a question, so it must not set off a tool. */
    private static boolean asking;

    private AreaMining() {
    }

    private static TagKey<Block> blockTag(String name) {
        return BlockTags.create(ResourceLocation.fromNamespaceAndPath(Reforge.MOD_ID, name));
    }

    /** 16x16x16 around a floor or ceiling. Hitting a wall digs a tunnel instead: one block below to thirteen above. */
    static Iterable<BlockPos> area(BlockPos origin, Player player) {
        HitResult looking = player.pick(10.0, 1.0F, false);
        boolean wall = looking instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK && hit.getDirection().getAxis() != Direction.Axis.Y;
        return BlockPos.betweenClosed(origin.offset(-RANGE, wall ? -1 : -RANGE, -RANGE), origin.offset(RANGE - 1, wall ? 13 : RANGE - 1, RANGE - 1));
    }

    static boolean isUnbreakable(Level level, BlockPos pos, BlockState state) {
        return state.getDestroySpeed(level, pos) < 0.0F;
    }

    static boolean mayMine(ServerLevel level, ServerPlayer player, BlockPos pos) {
        return level.isLoaded(pos) && level.mayInteract(player, pos)
                && !player.blockActionRestricted(level, pos, player.gameMode.getGameModeForPlayer());
    }

    /** Firing the break event per block lets land-claim mods protect their area. */
    static boolean isBreakAllowed(ServerLevel level, ServerPlayer player, BlockPos pos) {
        asking = true;
        try {
            return !CommonHooks.fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, pos, level.getBlockState(pos)).isCanceled();
        } finally {
            asking = false;
        }
    }

    /** Comes last, after land-claim mods have had their say about the block that was hit. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (asking || !(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() instanceof Tool tool && tool.mineArea(stack, event.getPos(), player)) {
            event.setCanceled(true);
        }
    }

    static void mine(ItemStack tool, BlockPos center, Iterable<BlockPos> positions, ServerPlayer player,
            Predicate<BlockState> canMine, Predicate<ItemStack> isTrash) {
        ServerLevel level = player.serverLevel();
        List<ItemStack> drops = new ArrayList<>();
        AABB mined = new AABB(center);
        int totalExperience = 0;
        for (BlockPos cursor : positions) {
            BlockPos pos = cursor.immutable();
            if (!mayMine(level, player, pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.getBlock() instanceof LiquidBlock || state.getBlock() instanceof GameMasterBlock || !canMine.test(state)) {
                continue;
            }
            if (!isBreakAllowed(level, player, pos)) {
                continue;
            }
            BlockEntity blockEntity = level.getBlockEntity(pos);
            boolean unbreakable = isUnbreakable(level, pos, state);
            int experience = state.getExpDrop(level, pos, blockEntity, player, tool);
            if (!state.onDestroyedByPlayer(level, pos, player, !player.isCreative(), level.getFluidState(pos))) {
                continue;
            }
            state.getBlock().destroy(level, pos, state);
            mined = mined.minmax(new AABB(pos));
            if (!player.isCreative()) {
                Block.getDrops(state, level, pos, blockEntity, player, tool).stream().filter(isTrash.negate()).forEach(drops::add);
                if (unbreakable) {
                    drops.add(new ItemStack(state.getBlock()));
                }
                totalExperience += experience;
            }
        }

        // Chest contents and torches knocked off walls spawn as loose items, so sweep those up too.
        for (ItemEntity loose : level.getEntitiesOfClass(ItemEntity.class, mined.inflate(1.0), item -> item.tickCount == 0)) {
            drops.add(loose.getItem().copy());
            loose.discard();
        }
        for (ItemStack cluster : MatterClusterItem.bundle(drops, level.registryAccess())) {
            Block.popResource(level, center, cluster);
        }
        if (totalExperience > 0) {
            level.getBlockState(center).getBlock().popExperience(level, center, totalExperience);
        }
    }
}
