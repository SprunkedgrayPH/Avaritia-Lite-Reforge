package reforge;

import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Its second mode digs a huge hole, throws away the dirt and rubble, and leaves ores in place. */
public class InfinityShovelItem extends ShovelItem implements AreaMining.Tool {
    public InfinityShovelItem(Properties properties) {
        super(InfinityTier.INSTANCE, properties.component(DataComponents.UNBREAKABLE, new Unbreakable(false)).attributes(createAttributes(InfinityTier.INSTANCE, 1.5F, -3.0F)));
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
        if (!AreaMode.isOn(stack) || !canMine(stack, player.level().getBlockState(pos))) {
            return false;
        }
        AreaMining.mine(stack, pos, AreaMining.area(pos, player), player, state -> canMine(stack, state), drop -> drop.is(AreaMining.TRASH));
        return true;
    }

    private static boolean canMine(ItemStack stack, BlockState state) {
        return state.is(AreaMining.AREA_MINEABLE) && state.getBlock().defaultDestroyTime() >= 0.0F
                && (!state.requiresCorrectToolForDrops() || stack.isCorrectToolForDrops(state) || state.is(AreaMining.RUBBLE));
    }
}
