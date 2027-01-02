package reforge;

import net.minecraft.world.IBlockReader;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResultType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockRayTraceResult;

public class ExtremeTableBlock extends Block {
    public ExtremeTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasTileEntity(BlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(BlockState state, IBlockReader level) {
        return new ExtremeTableBlockEntity();
    }

    @Override
    public ActionResultType use(BlockState state, World level, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        if (player instanceof ServerPlayerEntity && level.getBlockEntity(pos) instanceof ExtremeTableBlockEntity) {
            ExtremeTableBlockEntity table = (ExtremeTableBlockEntity) level.getBlockEntity(pos);
            ServerPlayerEntity serverPlayer = (ServerPlayerEntity) player;
            if (table.isInUse()) {
                player.displayClientMessage(new TranslationTextComponent("block.avaritia.extreme_crafting_table.in_use"), true);
            } else {
                serverPlayer.openMenu(table);
            }
        }
        return ActionResultType.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, World level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ExtremeTableBlockEntity) {
            ExtremeTableBlockEntity table = (ExtremeTableBlockEntity) level.getBlockEntity(pos);
            InventoryHelper.dropContents(level, pos, table.items);
        }
        super.onRemove(state, level, pos, newState, moving);
    }
}
