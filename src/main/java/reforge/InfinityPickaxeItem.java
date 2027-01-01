package reforge;

import net.minecraft.core.registries.Registries;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Holder;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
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
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = Reforge.MOD_ID)
public class InfinityPickaxeItem extends PickaxeItem implements AreaMining.Tool {
    private static final int FORTUNE = 10;
    private static final double LAUNCH_SPEED = 5.0;

    public InfinityPickaxeItem(Properties properties) {
        super(InfinityTier.INSTANCE, properties.component(DataComponents.UNBREAKABLE, new Unbreakable(false)).attributes(createAttributes(InfinityTier.INSTANCE, 1, -2.8F)));
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return AreaMode.isOn(stack) ? AreaMode.DIG_SPEED : InfinityTier.INSTANCE.getSpeed();
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown() && !level.isClientSide) {
            addFortune(player.getItemInHand(hand), level.registryAccess());
        }
        return AreaMode.use(level, player, hand);
    }

    /** As it comes out of the crafting table. */
    public static ItemStack lucky(HolderLookup.Provider registries) {
        ItemStack stack = new ItemStack(Reforge.INFINITY_PICKAXE.get());
        addFortune(stack, registries);
        return stack;
    }

    /** Crafted ones come with it. Switching modes adds it to any other. */
    private static void addFortune(ItemStack stack, HolderLookup.Provider registries) {
        Holder<Enchantment> fortune = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE);
        EnchantmentHelper.updateEnchantments(stack, enchantments -> enchantments.upgrade(fortune, FORTUNE));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

    /** In area mode it is a hammer, and sends whatever it hits flying. */
    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity victim, LivingEntity attacker) {
        if (AreaMode.isOn(stack) && !InfinityArmorItem.hasFullSet(victim)) {
            float angle = attacker.getYRot() * Mth.DEG_TO_RAD;
            victim.push(-Mth.sin(angle) * LAUNCH_SPEED, 2.0, Mth.cos(angle) * LAUNCH_SPEED);
            victim.hurtMarked = true;
        }
        return super.hurtEnemy(stack, victim, attacker);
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
        if (!AreaMining.isUnbreakable(level, pos, state) || !player.canInteractWithBlock(pos, 1.0) || !level.mayInteract(player, pos)) {
            return;
        }
        event.setCanceled(true);
        if (player.gameMode.destroyBlock(pos)) {
            Block.popResource(level, pos, new ItemStack(state.getBlock()));
        }
    }

    @Override
    public boolean mineArea(ItemStack stack, BlockPos pos, ServerPlayer player) {
        if (!AreaMode.isOn(stack) || !player.level().getBlockState(pos).is(AreaMining.AREA_MINEABLE)) {
            return false;
        }
        AreaMining.mine(stack, pos, AreaMining.area(pos, player), player, state -> state.is(AreaMining.AREA_MINEABLE), drop -> false);
        return true;
    }
}
