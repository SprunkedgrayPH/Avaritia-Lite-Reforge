package reforge;

import net.minecraft.world.EmptyBlockReader;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ShovelItem;
import net.minecraft.world.World;
import net.minecraft.block.BlockState;

/** Its second mode digs a huge hole, throws away the dirt and rubble, and leaves ores in place. */
public class InfinityShovelItem extends ShovelItem {
    public InfinityShovelItem(Properties properties) {
        super(InfinityTier.INSTANCE, 1.5F, -3.0F, properties);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return AreaMode.isOn(stack) ? AreaMode.DIG_SPEED : InfinityTier.INSTANCE.getSpeed();
    }

    @Override
    public ActionResult<ItemStack> use(World level, PlayerEntity player, Hand hand) {
        return AreaMode.use(level, player, hand);
    }

    @Override
    public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, PlayerEntity player) {
        if (!AreaMode.isOn(stack) || !canMine(stack, player.level.getBlockState(pos))) {
            return false;
        }
        if (player instanceof ServerPlayerEntity) {
            ServerPlayerEntity serverPlayer = (ServerPlayerEntity) player;
            AreaMining.mine(stack, pos, AreaMining.area(pos, player), serverPlayer, state -> canMine(stack, state), drop -> drop.getItem().is(AreaMining.TRASH));
        }
        return true;
    }

    private static boolean canMine(ItemStack stack, BlockState state) {
        return AreaMining.isAreaMineable(state) && state.getDestroySpeed(EmptyBlockReader.INSTANCE, BlockPos.ZERO) >= 0.0F
                && (state.getMaterial().isAlwaysDestroyable() || stack.canDestroySpecial(state) || state.is(AreaMining.RUBBLE));
    }
}
