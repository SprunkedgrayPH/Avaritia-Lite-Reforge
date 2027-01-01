package reforge;

import net.neoforged.neoforge.common.DataMapHooks;
import net.minecraft.core.component.BlockTransformer;
import net.minecraft.core.Holder;
import net.minecraft.util.Unit;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Tills a 9x9 field. Sneaking makes everything in that field grow instead. */
public class InfinityHoeItem extends Item {
    private static final int RADIUS = 4;

    public InfinityHoeItem(Properties properties) {
        super(properties.hoe(InfinityTier.MATERIAL, 0.0F, 0.0F).component(DataComponents.UNBREAKABLE, Unit.INSTANCE));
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
                if (level instanceof ServerLevel serverLevel) {
                    grow(serverLevel, pos, player, context.getHand(), hoe, hit);
                }
                continue;
            }
            UseOnContext tilling = new UseOnContext(level, player, context.getHand(), hoe, hit);
            if (canTill(level, pos, hoe)
                    && (level.isClientSide() || isAllowed(player, context.getHand(), hit))) {
                super.useOn(tilling);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static boolean canTill(Level level, BlockPos pos, ItemStack hoe) {
        Holder<BlockTransformer> tilling = hoe.get(DataComponents.BLOCK_TRANSFORMER);
        if (tilling == null) {
            return false;
        }
        for (BlockTransformer.BlockTransformData change : DataMapHooks.appendDatamapTransformers(tilling, tilling.value().transforms())) {
            if (!change.disallowedFaces().contains(Direction.UP) && change.blockStateProvider().value().getOptionalState(level, level.getRandom(), pos) != null) {
                return true;
            }
        }
        return false;
    }

    private static void grow(ServerLevel level, BlockPos pos, Player player, InteractionHand hand, ItemStack hoe, BlockHitResult hit) {
        BlockState state = level.getBlockState(pos);
        // Skips grass, which would otherwise cover the whole field in flowers.
        if (state.getBlock() instanceof BonemealableBlock plant && !state.isSolidRender()
                && plant.isValidBonemealTarget(level, pos, state, BonemealSource.INTERACTION) && isAllowed(player, hand, hit)
                && !EventHooks.fireBonemealEvent(player, level, pos, state, BonemealSource.INTERACTION, hoe.copy()).isCanceled()) {
            plant.performBonemeal(level, level.getRandom(), pos, state, BonemealSource.INTERACTION);
        }
    }

    /** The game only asks land-claim mods about the clicked block, so ask about each of the others too. */
    private static boolean isAllowed(Player player, InteractionHand hand, BlockHitResult hit) {
        PlayerInteractEvent.RightClickBlock event = CommonHooks.onRightClickBlock(player, hand, hit.getBlockPos(), hit);
        return !event.isCanceled() && !event.getUseItem().isFalse();
    }
}
