package reforge;

import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** The second mode of the World Breaker and Planet Eater, switched with sneak + right-click. */
public final class AreaMode {
    private static final String TAG = "AreaMode";
    /** Digging a whole area takes a moment, as in the original. */
    static final float DIG_SPEED = 12.5F;

    private AreaMode() {
    }

    public static boolean isOn(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(TAG);
    }

    /** Flying or falling doesn't slow these tools down. */
    public static float digSpeed(Player player, float speed) {
        return !player.onGround && isOn(player.getMainHandItem()) ? speed * 5.0F : speed;
    }

    static InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isSneaking()) {
            return new InteractionResultHolder<>(InteractionResult.PASS, stack);
        }
        if (!level.isClientSide) {
            boolean turnedOn = !isOn(stack);
            stack.getOrCreateTag().putBoolean(TAG, turnedOn);
            player.displayClientMessage(new TranslatableComponent(turnedOn ? "tip.avaritia.mode.area" : "tip.avaritia.mode.single"), true);
        }
        return new InteractionResultHolder<>(InteractionResult.SUCCESS, stack);
    }
}
