package reforge;

import net.minecraft.block.JigsawBlock;
import net.minecraft.block.StructureBlock;
import net.minecraft.block.CommandBlockBlock;
import net.minecraft.block.material.Material;
import com.google.common.collect.ImmutableSet;
import java.util.Set;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.Tag;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.block.FlowingFluidBlock;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.common.ForgeHooks;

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
    static final Tag<Item> TRASH = new ItemTags.Wrapper(new ResourceLocation(Reforge.MOD_ID, "planet_eater_trash"));
    private static final Set<Material> AXE_MATERIALS = ImmutableSet.of(Material.WOOD, Material.LEAVES, Material.PLANT,
            Material.REPLACEABLE_PLANT, Material.WATER_PLANT, Material.REPLACEABLE_WATER_PLANT,
            Material.BAMBOO, Material.BAMBOO_SAPLING, Material.VEGETABLE);
    private static final Tag<Block> AXE_CLEARS = blockTag("natures_ruin_clears");

    private static final int RANGE = 8;

    private AreaMining() {
    }

    private static Tag<Block> blockTag(String name) {
        return new BlockTags.Wrapper(new ResourceLocation(Reforge.MOD_ID, name));
    }

    static boolean isAreaMineable(BlockState state) {
        return AREA_MATERIALS.contains(state.getMaterial()) || state.is(AREA_MINEABLE);
    }

    static boolean isClearedByAxe(BlockState state) {
        return AXE_MATERIALS.contains(state.getMaterial()) || state.is(AXE_CLEARS);
    }

    private static boolean isForGameMasters(Block block) {
        return block instanceof CommandBlockBlock || block instanceof StructureBlock || block instanceof JigsawBlock;
    }

    /** Players can only tell this themselves on the client. */
    private static RayTraceResult lookingAt(PlayerEntity player) {
        Vec3d eyes = player.getEyePosition(1.0F);
        return player.level.clip(new RayTraceContext(eyes, eyes.add(player.getViewVector(1.0F).scale(10.0)),
                RayTraceContext.BlockMode.OUTLINE, RayTraceContext.FluidMode.NONE, player));
    }

    /** 16x16x16 around a floor or ceiling. Hitting a wall digs a tunnel instead: one block below to thirteen above. */
    static Iterable<BlockPos> area(BlockPos origin, PlayerEntity player) {
        RayTraceResult looking = lookingAt(player);
        boolean wall = looking instanceof BlockRayTraceResult && ((BlockRayTraceResult) looking).getType() == RayTraceResult.Type.BLOCK && ((BlockRayTraceResult) looking).getDirection().getAxis() != Direction.Axis.Y;
        return BlockPos.betweenClosed(origin.offset(-RANGE, wall ? -1 : -RANGE, -RANGE), origin.offset(RANGE - 1, wall ? 13 : RANGE - 1, RANGE - 1));
    }

    static boolean isUnbreakable(World level, BlockPos pos, BlockState state) {
        return state.getDestroySpeed(level, pos) < 0.0F;
    }

    static boolean mayMine(ServerWorld level, ServerPlayerEntity player, BlockPos pos) {
        return level.isLoaded(pos) && level.mayInteract(player, pos)
                && !player.blockActionRestricted(level, pos, player.gameMode.getGameModeForPlayer());
    }

    static void mine(ItemStack tool, BlockPos center, Iterable<BlockPos> positions, ServerPlayerEntity player,
            Predicate<BlockState> canMine, Predicate<ItemStack> isTrash) {
        ServerWorld level = player.getLevel();
        List<ItemStack> drops = new ArrayList<>();
        AxisAlignedBB mined = new AxisAlignedBB(center);
        int totalExperience = 0;
        for (BlockPos cursor : positions) {
            BlockPos pos = cursor.immutable();
            if (!mayMine(level, player, pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.getBlock() instanceof FlowingFluidBlock || isForGameMasters(state.getBlock()) || !canMine.test(state)) {
                continue;
            }
            // Firing the break event per block lets land-claim mods protect their area.
            int experience = ForgeHooks.onBlockBreakEvent(level, player.gameMode.getGameModeForPlayer(), player, pos);
            if (experience == -1) {
                continue;
            }
            TileEntity blockEntity = level.getBlockEntity(pos);
            boolean unbreakable = isUnbreakable(level, pos, state);
            if (!state.removedByPlayer(level, pos, player, !player.isCreative(), level.getFluidState(pos))) {
                continue;
            }
            state.getBlock().destroy(level, pos, state);
            mined = mined.minmax(new AxisAlignedBB(pos));
            if (!player.isCreative()) {
                Block.getDrops(state, level, pos, blockEntity, player, tool).stream().filter(isTrash.negate()).forEach(drops::add);
                if (unbreakable) {
                    drops.add(new ItemStack(state.getBlock()));
                }
                totalExperience += experience;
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
        if (totalExperience > 0) {
            level.getBlockState(center).getBlock().popExperience(level, center, totalExperience);
        }
    }
}
