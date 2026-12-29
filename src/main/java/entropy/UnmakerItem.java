package entropy;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Entropy.MOD_ID)
public class UnmakerItem extends PickaxeItem {
    private static final String AREA_MODE = "AreaMode";
    private static final int AREA_RADIUS = 4;

    public UnmakerItem(Properties properties) {
        super(TerminalTier.INSTANCE, 1, -2.8F, properties);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return TerminalTier.INSTANCE.getSpeed();
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return true;
    }

    public static boolean isAreaMode(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(AREA_MODE);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            boolean areaMode = !isAreaMode(stack);
            stack.getOrCreateTag().putBoolean(AREA_MODE, areaMode);
            player.displayClientMessage(modeName(areaMode), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** The game never lets a survival player break bedrock and similar blocks, so those are handled here. */
    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !(event.getItemStack().getItem() instanceof UnmakerItem)
                || event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START
                || player.isCreative()) {
            return;
        }
        ServerLevel level = player.serverLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!isUnbreakable(level, pos, state) || !player.canReach(pos, 1.5) || !level.mayInteract(player, pos)) {
            return;
        }
        event.setCanceled(true);
        if (player.gameMode.destroyBlock(pos)) {
            Block.popResource(level, pos, new ItemStack(state.getBlock()));
        }
    }

    @Override
    public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, Player player) {
        if (!isAreaMode(stack)) {
            return false;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            mineArea(stack, pos, serverPlayer);
        }
        return true;
    }

    private static void mineArea(ItemStack tool, BlockPos center, ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        List<ItemStack> drops = new ArrayList<>();
        int totalExperience = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-AREA_RADIUS, -AREA_RADIUS, -AREA_RADIUS),
                center.offset(AREA_RADIUS, AREA_RADIUS, AREA_RADIUS))) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.getBlock() instanceof LiquidBlock || state.getBlock() instanceof GameMasterBlock
                    || !level.mayInteract(player, pos)
                    || player.blockActionRestricted(level, pos, player.gameMode.getGameModeForPlayer())) {
                continue;
            }
            // Firing the break event per block lets land-claim mods protect their area.
            int experience = ForgeHooks.onBlockBreakEvent(level, player.gameMode.getGameModeForPlayer(), player, pos);
            if (experience == -1) {
                continue;
            }
            BlockEntity blockEntity = level.getBlockEntity(pos);
            boolean unbreakable = isUnbreakable(level, pos, state);
            if (!state.onDestroyedByPlayer(level, pos, player, !player.isCreative(), level.getFluidState(pos))) {
                continue;
            }
            state.getBlock().destroy(level, pos, state);
            if (!player.isCreative()) {
                drops.addAll(Block.getDrops(state, level, pos, blockEntity, player, tool));
                if (unbreakable) {
                    drops.add(new ItemStack(state.getBlock()));
                }
                totalExperience += experience;
            }
        }

        // Chest contents and torches knocked off walls spawn as loose items, so sweep those up too.
        for (ItemEntity loose : level.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(AREA_RADIUS + 1), item -> item.tickCount == 0)) {
            drops.add(loose.getItem().copy());
            loose.discard();
        }
        for (ItemStack remnant : RemnantItem.bundle(drops)) {
            Block.popResource(level, center, remnant);
        }
        if (totalExperience > 0) {
            level.getBlockState(center).getBlock().popExperience(level, center, totalExperience);
        }
    }

    private static boolean isUnbreakable(Level level, BlockPos pos, BlockState state) {
        return state.getDestroySpeed(level, pos) < 0.0F;
    }

    private static Component modeName(boolean areaMode) {
        return Component.translatable(areaMode ? "item.entropy.unmaker.mode.area" : "item.entropy.unmaker.mode.single");
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.entropy.unmaker.tooltip").withStyle(ChatFormatting.GRAY));
        tooltip.add(modeName(isAreaMode(stack)).copy().withStyle(ChatFormatting.DARK_PURPLE));
    }
}
