package reforge;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class InfinityPickaxeItem extends PickaxeItem implements AreaTool {
    private static final int FORTUNE = 10;
    private static final double LAUNCH_SPEED = 5.0;

    public InfinityPickaxeItem(Properties properties) {
        super(InfinityTier.INSTANCE, 1, -2.8F, properties);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return AreaMode.isOn(stack) ? AreaMode.DIG_SPEED : InfinityTier.INSTANCE.getSpeed();
    }

    @Override
    public boolean canDestroySpecial(BlockState state) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown() && !level.isClientSide) {
            addFortune(player.getItemInHand(hand));
        }
        return AreaMode.use(level, player, hand);
    }

    @Override
    public ItemStack getDefaultInstance() {
        ItemStack stack = new ItemStack(this);
        addFortune(stack);
        return stack;
    }

    /** Crafted ones come with it. Switching modes adds it to any other. */
    private static void addFortune(ItemStack stack) {
        Map<Enchantment, Integer> enchantments = EnchantmentHelper.getEnchantments(stack);
        if (enchantments.getOrDefault(Enchantments.BLOCK_FORTUNE, 0) < FORTUNE) {
            enchantments.put(Enchantments.BLOCK_FORTUNE, FORTUNE);
            EnchantmentHelper.setEnchantments(enchantments, stack);
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

    /** In area mode it is a hammer, and sends whatever it hits flying. */
    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity victim, LivingEntity attacker) {
        if (AreaMode.isOn(stack) && !InfinityArmorItem.hasFullSet(victim)) {
            float angle = attacker.yRot * (float) (Math.PI / 180.0);
            victim.push(-Mth.sin(angle) * LAUNCH_SPEED, 2.0, Mth.cos(angle) * LAUNCH_SPEED);
            victim.hurtMarked = true;
        }
        return super.hurtEnemy(stack, victim, attacker);
    }

    /** The game never lets a survival player break bedrock and similar blocks, so those are handled here. */
    static InteractionResult onLeftClickBlock(Player attacker, Level world, InteractionHand hand, BlockPos pos, Direction side) {
        if (!(attacker instanceof ServerPlayer) || ((ServerPlayer) attacker).isCreative() || ((ServerPlayer) attacker).isSpectator()
                || !(((ServerPlayer) attacker).getItemInHand(hand).getItem() instanceof InfinityPickaxeItem)) {
            return InteractionResult.PASS;
        }
        ServerPlayer player = (ServerPlayer) attacker;
        ServerLevel level = player.getLevel();
        BlockState state = level.getBlockState(pos);
        boolean canReach = player.getEyePosition(1.0F).distanceToSqr(new Vec3(pos).add(0.5, 0.5, 0.5)) <= 36.0;
        if (!AreaMining.isUnbreakable(level, pos, state) || !canReach || !level.mayInteract(player, pos)) {
            return InteractionResult.PASS;
        }
        if (player.gameMode.destroyBlock(pos)) {
            Block.popResource(level, pos, new ItemStack(state.getBlock()));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean mineArea(ItemStack stack, BlockPos pos, ServerPlayer player) {
        if (!AreaMode.isOn(stack) || !AreaMining.isAreaMineable(player.level.getBlockState(pos))) {
            return false;
        }
        AreaMining.mine(stack, pos, AreaMining.area(pos, player), player, AreaMining::isAreaMineable, drop -> false);
        return true;
    }
}
