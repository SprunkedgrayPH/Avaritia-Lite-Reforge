package reforge;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResultType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.HoeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUseContext;
import net.minecraft.world.World;
import net.minecraft.block.IGrowable;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;

/** Tills a 9x9 field. Sneaking makes everything in that field grow instead. */
public class InfinityHoeItem extends HoeItem {
    private static final int RADIUS = 4;

    public InfinityHoeItem(Properties properties) {
        super(InfinityTier.INSTANCE, 0, 0.0F, properties);
    }

    @Override
    public ActionResultType useOn(ItemUseContext context) {
        PlayerEntity player = context.getPlayer();
        if (player == null) {
            return ActionResultType.PASS;
        }
        World level = context.getLevel();
        ItemStack hoe = context.getItemInHand();
        BlockPos center = context.getClickedPos();
        for (BlockPos cursor : BlockPos.betweenClosed(center.offset(-RADIUS, -1, -RADIUS), center.offset(RADIUS, 1, RADIUS))) {
            BlockPos pos = cursor.immutable();
            if (!player.mayUseItemAt(pos, Direction.UP, hoe) || !level.mayInteract(player, pos)) {
                continue;
            }
            BlockRayTraceResult hit = new BlockRayTraceResult(Vector3d.atCenterOf(pos), Direction.UP, pos, false);
            if (context.isSecondaryUseActive()) {
                if (level instanceof ServerWorld) {
                    ServerWorld serverLevel = (ServerWorld) level;
                    grow(serverLevel, pos, player, context.getHand(), hoe, hit);
                }
                continue;
            }
            ItemUseContext tilling = new ItemUseContext(level, player, context.getHand(), hoe, hit);
            if (TILLABLES.containsKey(level.getBlockState(pos).getBlock()) && level.isEmptyBlock(pos.above())
                    && (level.isClientSide || isAllowed(player, context.getHand(), hit))) {
                super.useOn(tilling);
            }
        }
        return ActionResultType.sidedSuccess(level.isClientSide);
    }

    private static void grow(ServerWorld level, BlockPos pos, PlayerEntity player, Hand hand, ItemStack hoe, BlockRayTraceResult hit) {
        BlockState state = level.getBlockState(pos);
        // Skips grass, which would otherwise cover the whole field in flowers.
        if (state.getBlock() instanceof IGrowable && !state.isSolidRender(level, pos)
                && ((IGrowable) state.getBlock()).isValidBonemealTarget(level, pos, state, false) && isAllowed(player, hand, hit)
                && ForgeEventFactory.onApplyBonemeal(player, level, pos, state, hoe.copy()) == 0) {
            IGrowable plant = (IGrowable) state.getBlock();
            plant.performBonemeal(level, level.random, pos, state);
        }
    }

    /** The game only asks land-claim mods about the clicked block, so ask about each of the others too. */
    private static boolean isAllowed(PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        PlayerInteractEvent.RightClickBlock event = ForgeHooks.onRightClickBlock(player, hand, hit.getBlockPos(), hit);
        return !event.isCanceled() && event.getUseItem() != Event.Result.DENY;
    }
}
