package reforge;

import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import reforge.client.CosmicRenderer;

/** Digs a 9x9x9 hole while its owner sneaks. */
public class InfinityShovelItem extends ShovelItem {
    public InfinityShovelItem(Properties properties) {
        super(InfinityTier.INSTANCE, 1.5F, -3.0F, properties);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return InfinityTier.INSTANCE.getSpeed();
    }

    @Override
    public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, Player player) {
        if (!player.isShiftKeyDown()) {
            return false;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            AreaMining.mineCube(stack, pos, serverPlayer);
        }
        return true;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(CosmicRenderer.EXTENSIONS);
    }
}
