package reforge;

import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ActionResultType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The second mode of the World Breaker and Planet Eater, switched with sneak + right-click. */
@Mod.EventBusSubscriber(modid = Reforge.MOD_ID)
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
    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (!event.getPlayer().onGround && isOn(event.getPlayer().getMainHandItem())) {
            event.setNewSpeed(event.getNewSpeed() * 5.0F);
        }
    }

    static ActionResult<ItemStack> use(World level, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isSneaking()) {
            return new ActionResult<>(ActionResultType.PASS, stack);
        }
        if (!level.isClientSide) {
            boolean turnedOn = !isOn(stack);
            stack.getOrCreateTag().putBoolean(TAG, turnedOn);
            player.displayClientMessage(new TranslationTextComponent(turnedOn ? "tip.avaritia.mode.area" : "tip.avaritia.mode.single"), true);
        }
        return new ActionResult<>(ActionResultType.SUCCESS, stack);
    }
}
