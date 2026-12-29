package reforge;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Reforge.MOD_ID)
public class InfinityPickaxeItem extends PickaxeItem {
    public InfinityPickaxeItem(Properties properties) {
        super(InfinityTier.INSTANCE, 1, -2.8F, properties);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return InfinityTier.INSTANCE.getSpeed();
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return AreaMode.use(level, player, hand);
    }

    /** The game never lets a survival player break bedrock and similar blocks, so those are handled here. */
    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !(event.getItemStack().getItem() instanceof InfinityPickaxeItem)
                || event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START
                || player.isCreative()) {
            return;
        }
        ServerLevel level = player.serverLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!AreaMining.isUnbreakable(level, pos, state) || !player.canReach(pos, 1.5) || !level.mayInteract(player, pos)) {
            return;
        }
        event.setCanceled(true);
        if (player.gameMode.destroyBlock(pos)) {
            Block.popResource(level, pos, new ItemStack(state.getBlock()));
        }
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
