package reforge;

import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import reforge.client.CosmicRenderer;

/** Tills a 9x9 field. Sneaking makes everything in that field grow instead. */
public class InfinityHoeItem extends HoeItem {
    private static final int RADIUS = 4;

    public InfinityHoeItem(Properties properties) {
        super(InfinityTier.INSTANCE, 0, 0.0F, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        boolean grow = context.isSecondaryUseActive();
        BlockPos center = context.getClickedPos();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, -1, -RADIUS), center.offset(RADIUS, 1, RADIUS))) {
            if (player != null && !player.mayUseItemAt(pos, Direction.UP, context.getItemInHand())
                    || player != null && !context.getLevel().mayInteract(player, pos)) {
                continue;
            }
            if (!grow) {
                super.useOn(new UseOnContext(context.getLevel(), player, context.getHand(), context.getItemInHand(),
                        new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos.immutable(), false)));
            } else if (context.getLevel() instanceof ServerLevel level) {
                BlockState state = level.getBlockState(pos);
                // Skips grass, which would otherwise cover the whole field in flowers.
                if (state.getBlock() instanceof BonemealableBlock plant && !state.isSolidRender(level, pos)
                        && plant.isValidBonemealTarget(level, pos, state, false)) {
                    plant.performBonemeal(level, level.random, pos.immutable(), state);
                }
            }
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(CosmicRenderer.EXTENSIONS);
    }
}
