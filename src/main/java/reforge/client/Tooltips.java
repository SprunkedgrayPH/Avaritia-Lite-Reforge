package reforge.client;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import reforge.InfinitySwordItem;
import reforge.Reforge;

/** Adds the one-line descriptions, and the sword's moving rainbow damage. */
@Mod.EventBusSubscriber(modid = Reforge.MOD_ID, value = Dist.CLIENT)
public class Tooltips {
    private static final ChatFormatting[] RAINBOW = {ChatFormatting.RED, ChatFormatting.GOLD, ChatFormatting.YELLOW, ChatFormatting.GREEN,
            ChatFormatting.AQUA, ChatFormatting.BLUE, ChatFormatting.LIGHT_PURPLE};
    private static final int MILLIS_PER_STEP = 80;

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<Component> lines = event.getToolTip();
        String description = stack.getDescriptionId() + ".tooltip";
        if (description.contains(Reforge.MOD_ID) && I18n.exists(description)) {
            lines.add(1, Component.translatable(description).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
        if (stack.getItem() instanceof InfinitySwordItem) {
            String damage = I18n.get("attribute.name.generic.attack_damage");
            lines.replaceAll(line -> line.getString().contains(damage)
                    ? Component.literal(" +").withStyle(ChatFormatting.BLUE).append(rainbow(I18n.get("tip.avaritia_reforge.infinity"))).append(" " + damage)
                    : line);
        }
    }

    private static Component rainbow(String text) {
        int offset = (int) (Util.getMillis() / MILLIS_PER_STEP % RAINBOW.length);
        MutableComponent result = Component.empty();
        for (int index = 0; index < text.length(); index++) {
            result.append(Component.literal(text.substring(index, index + 1)).withStyle(RAINBOW[(index + RAINBOW.length - offset) % RAINBOW.length]));
        }
        return result;
    }
}
