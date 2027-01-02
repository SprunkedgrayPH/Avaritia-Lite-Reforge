package reforge;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import com.google.common.collect.ImmutableSet;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.tag.TagRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.Tag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CommandBlock;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.JigsawBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.StructureBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Mines many blocks at once and packs the drops into a Matter Cluster. */
final class AreaMining {
    /** Stone, soil, metal, glass and ice: what the original's area modes dig. Wood and chests stay. */
    private static final Set<Material> AREA_MATERIALS = ImmutableSet.of(Material.STONE, Material.METAL, Material.HEAVY_METAL, Material.PISTON,
            Material.GRASS, Material.DIRT, Material.SAND, Material.CLAY, Material.TOP_SNOW, Material.SNOW, Material.ICE, Material.ICE_SOLID,
            Material.GLASS, Material.BUILDABLE_GLASS);
    private static final Tag<Block> AREA_MINEABLE = blockTag("area_mineable");
    /** The stone a Planet Eater digs through, although a shovel can't harvest it. */
    static final Tag<Block> RUBBLE = blockTag("planet_eater_rubble");
    /** What a Planet Eater throws away. */
    static final Tag<Item> TRASH = TagRegistry.item(new ResourceLocation(Reforge.MOD_ID, "planet_eater_trash"));
    private static final Set<Material> AXE_MATERIALS = ImmutableSet.of(Material.WOOD, Material.LEAVES, Material.PLANT,
            Material.REPLACEABLE_PLANT, Material.WATER_PLANT, Material.REPLACEABLE_WATER_PLANT,
            Material.BAMBOO, Material.BAMBOO_SAPLING, Material.VEGETABLE);
    private static final Tag<Block> AXE_CLEARS = blockTag("natures_ruin_clears");

    private static final int RANGE = 8;

    /** Set while other mods are asked about a block, so that this mod does not take that for a new block to mine. */
    private static boolean asking;

    private AreaMining() {
    }

    private static Tag<Block> blockTag(String name) {
        return TagRegistry.block(new ResourceLocation(Reforge.MOD_ID, name));
    }

    static boolean isAreaMineable(BlockState state) {
        return AREA_MATERIALS.contains(state.getMaterial()) || state.is(AREA_MINEABLE);
    }

    static boolean isClearedByAxe(BlockState state) {
        return AXE_MATERIALS.contains(state.getMaterial()) || state.is(AXE_CLEARS);
    }

    private static boolean isForGameMasters(Block block) {
        return block instanceof CommandBlock || block instanceof StructureBlock || block instanceof JigsawBlock;
    }

    /** Players can only tell this themselves on the client. */
    private static HitResult lookingAt(Player player) {
        Vec3 eyes = player.getEyePosition(1.0F);
        return player.level.clip(new ClipContext(eyes, eyes.add(player.getViewVector(1.0F).scale(10.0)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
    }

    /** 16x16x16 around a floor or ceiling. Hitting a wall digs a tunnel instead: one block below to thirteen above. */
    static Iterable<BlockPos> area(BlockPos origin, Player player) {
        HitResult looking = lookingAt(player);
        boolean wall = looking instanceof BlockHitResult && ((BlockHitResult) looking).getType() == HitResult.Type.BLOCK && ((BlockHitResult) looking).getDirection().getAxis() != Direction.Axis.Y;
        return BlockPos.betweenClosed(origin.offset(-RANGE, wall ? -1 : -RANGE, -RANGE), origin.offset(RANGE - 1, wall ? 13 : RANGE - 1, RANGE - 1));
    }

    static boolean isUnbreakable(Level level, BlockPos pos, BlockState state) {
        return state.getDestroySpeed(level, pos) < 0.0F;
    }

    static boolean mayMine(ServerLevel level, ServerPlayer player, BlockPos pos) {
        return level.isLoaded(pos) && level.mayInteract(player, pos)
                && !player.blockActionRestricted(level, pos, player.gameMode.getGameModeForPlayer());
    }

    /** Asks other mods, so that land claims are respected. */
    static boolean isAllowed(ServerLevel level, ServerPlayer player, BlockPos pos) {
        boolean wasAsking = asking;
        asking = true;
        try {
            return PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, level.getBlockState(pos), level.getBlockEntity(pos));
        } finally {
            asking = wasAsking;
        }
    }

    /** Lets a tool mine its whole area in place of the one block. */
    static boolean beforeBreak(Level level, Player player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        ItemStack stack = player.getMainHandItem();
        return asking || !(player instanceof ServerPlayer && stack.getItem() instanceof AreaTool && ((AreaTool) stack.getItem()).mineArea(stack, pos, ((ServerPlayer) player)));
    }

    static void mine(ItemStack tool, BlockPos center, Iterable<BlockPos> positions, ServerPlayer player,
            Predicate<BlockState> canMine, Predicate<ItemStack> isTrash) {
        ServerLevel level = player.getLevel();
        List<ItemStack> drops = new ArrayList<>();
        AABB mined = new AABB(center);
        for (BlockPos cursor : positions) {
            BlockPos pos = cursor.immutable();
            if (!mayMine(level, player, pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.getBlock() instanceof LiquidBlock || isForGameMasters(state.getBlock()) || !canMine.test(state)) {
                continue;
            }
            if (!isAllowed(level, player, pos)) {
                continue;
            }
            BlockEntity blockEntity = level.getBlockEntity(pos);
            boolean unbreakable = isUnbreakable(level, pos, state);
            state.getBlock().playerWillDestroy(level, pos, state, player);
            if (!level.removeBlock(pos, false)) {
                continue;
            }
            state.getBlock().destroy(level, pos, state);
            PlayerBlockBreakEvents.AFTER.invoker().afterBlockBreak(level, player, pos, state, blockEntity);
            mined = mined.minmax(new AABB(pos));
            if (!player.isCreative()) {
                Block.getDrops(state, level, pos, blockEntity, player, tool).stream().filter(isTrash.negate()).forEach(drops::add);
                if (unbreakable) {
                    drops.add(new ItemStack(state.getBlock()));
                }
                // Silverfish would pour out by the dozen.
                if (!(state.getBlock() instanceof InfestedBlock)) {
                    state.spawnAfterBreak(level, pos, tool);
                }
            }
        }

        // Chest contents and torches knocked off walls spawn as loose items, so sweep those up too.
        for (ItemEntity loose : level.getEntitiesOfClass(ItemEntity.class, mined.inflate(1.0), item -> item.isAlive() && item.tickCount == 0)) {
            drops.add(loose.getItem().copy());
            loose.remove();
        }
        for (ItemStack cluster : MatterClusterItem.bundle(drops)) {
            Block.popResource(level, center, cluster);
        }
    }
}
