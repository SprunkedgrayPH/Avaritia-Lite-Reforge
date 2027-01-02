package reforge;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Its second mode digs a huge hole, throws away the dirt and rubble, and leaves ores in place. */
public class InfinityShovelItem extends ShovelItem implements AreaTool {
    public InfinityShovelItem(Properties properties) {
        super(InfinityTier.INSTANCE, 1.5F, -3.0F, properties);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return AreaMode.isOn(stack) ? AreaMode.DIG_SPEED : InfinityTier.INSTANCE.getSpeed();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return AreaMode.use(level, player, hand);
    }

    @Override
    public boolean mineArea(ItemStack stack, BlockPos pos, ServerPlayer player) {
        if (!AreaMode.isOn(stack) || !canMine(stack, player.level.getBlockState(pos))) {
            return false;
        }
        AreaMining.mine(stack, pos, AreaMining.area(pos, player), player, state -> canMine(stack, state), drop -> drop.getItem().is(AreaMining.TRASH));
        return true;
    }

    private static boolean canMine(ItemStack stack, BlockState state) {
        return AreaMining.isAreaMineable(state) && state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) >= 0.0F
                && (state.getMaterial().isAlwaysDestroyable() || stack.canDestroySpecial(state) || state.is(AreaMining.RUBBLE));
    }
}
