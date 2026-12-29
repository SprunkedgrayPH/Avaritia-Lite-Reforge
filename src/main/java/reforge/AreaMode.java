package reforge;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** The second mode of the World Breaker and Planet Eater, switched with sneak + right-click. */
public final class AreaMode {
    private static final String TAG = "AreaMode";

    private AreaMode() {
    }

    public static boolean isOn(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(TAG);
    }

    static InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            boolean turnedOn = !isOn(stack);
            stack.getOrCreateTag().putBoolean(TAG, turnedOn);
            player.displayClientMessage(Component.translatable(turnedOn ? "tip.avaritia_reforge.mode.area" : "tip.avaritia_reforge.mode.single"), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
