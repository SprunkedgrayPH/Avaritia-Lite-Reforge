package reforge;

import net.minecraft.world.level.BlockGetter;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class ExtremeTableBlock extends Block {
    public ExtremeTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasTileEntity(BlockState state) {
        return true;
    }

    @Override
    public BlockEntity createTileEntity(BlockState state, BlockGetter level) {
        return new ExtremeTableBlockEntity();
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player instanceof ServerPlayer && level.getBlockEntity(pos) instanceof ExtremeTableBlockEntity) {
            ExtremeTableBlockEntity table = (ExtremeTableBlockEntity) level.getBlockEntity(pos);
            ServerPlayer serverPlayer = (ServerPlayer) player;
            if (table.isInUse()) {
                player.displayClientMessage(new TranslatableComponent("block.avaritia.extreme_crafting_table.in_use"), true);
            } else {
                serverPlayer.openMenu(table);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ExtremeTableBlockEntity) {
            ExtremeTableBlockEntity table = (ExtremeTableBlockEntity) level.getBlockEntity(pos);
            Containers.dropContents(level, pos, table.items);
        }
        super.onRemove(state, level, pos, newState, moving);
    }
}
