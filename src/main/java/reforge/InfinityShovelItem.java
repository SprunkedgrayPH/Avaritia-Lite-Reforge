package reforge;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Its second mode digs a 9x9x9 hole. */
public class InfinityShovelItem extends ShovelItem {
    public InfinityShovelItem(Properties properties) {
        super(InfinityTier.INSTANCE, 1.5F, -3.0F, properties);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return InfinityTier.INSTANCE.getSpeed();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return AreaMode.use(level, player, hand);
    }

    @Override
    public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, Player player) {
        if (!AreaMode.isOn(stack)) {
            return false;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            AreaMining.mineCube(stack, pos, serverPlayer);
        }
        return true;
    }
}
