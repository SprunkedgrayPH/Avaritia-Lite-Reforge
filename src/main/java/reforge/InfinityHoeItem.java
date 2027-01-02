package reforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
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
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        ItemStack hoe = context.getItemInHand();
        BlockPos center = context.getClickedPos();
        for (BlockPos cursor : BlockPos.betweenClosed(center.offset(-RADIUS, -1, -RADIUS), center.offset(RADIUS, 1, RADIUS))) {
            BlockPos pos = cursor.immutable();
            if (!player.mayUseItemAt(pos, Direction.UP, hoe) || !level.mayInteract(player, pos)) {
                continue;
            }
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
            if (context.isSecondaryUseActive()) {
                if (level instanceof ServerLevel) {
                    ServerLevel serverLevel = (ServerLevel) level;
                    grow(serverLevel, pos, player, context.getHand(), hoe, hit);
                }
                continue;
            }
            UseOnContext tilling = new UseOnContext(level, player, context.getHand(), hoe, hit);
            if (TILLABLES.containsKey(level.getBlockState(pos).getBlock()) && level.isEmptyBlock(pos.above())
                    && (level.isClientSide || isAllowed(player, context.getHand(), hit))) {
                super.useOn(tilling);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void grow(ServerLevel level, BlockPos pos, Player player, InteractionHand hand, ItemStack hoe, BlockHitResult hit) {
        BlockState state = level.getBlockState(pos);
        // Skips grass, which would otherwise cover the whole field in flowers.
        if (state.getBlock() instanceof BonemealableBlock && !state.isSolidRender(level, pos)
                && ((BonemealableBlock) state.getBlock()).isValidBonemealTarget(level, pos, state, false) && isAllowed(player, hand, hit)
                && ForgeEventFactory.onApplyBonemeal(player, level, pos, state, hoe.copy()) == 0) {
            BonemealableBlock plant = (BonemealableBlock) state.getBlock();
            plant.performBonemeal(level, level.random, pos, state);
        }
    }

    /** The game only asks land-claim mods about the clicked block, so ask about each of the others too. */
    private static boolean isAllowed(Player player, InteractionHand hand, BlockHitResult hit) {
        PlayerInteractEvent.RightClickBlock event = ForgeHooks.onRightClickBlock(player, hand, hit.getBlockPos(), hit);
        return !event.isCanceled() && event.getUseItem() != Event.Result.DENY;
    }
}
