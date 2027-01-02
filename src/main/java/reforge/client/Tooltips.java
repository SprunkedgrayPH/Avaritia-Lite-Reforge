package reforge.client;

import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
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

/** Adds the one-line descriptions, and the sword's moving rainbow damage and the boots' speed. */
@Mod.EventBusSubscriber(modid = Reforge.MOD_ID, value = Dist.CLIENT)
public class Tooltips {
    private static final ChatFormatting[] RAINBOW = {ChatFormatting.RED, ChatFormatting.GOLD, ChatFormatting.YELLOW, ChatFormatting.GREEN,
            ChatFormatting.AQUA, ChatFormatting.BLUE, ChatFormatting.LIGHT_PURPLE};
    private static final int MILLIS_PER_STEP = 80;
    private static final ChatFormatting[] SANIC = {ChatFormatting.BLUE, ChatFormatting.BLUE, ChatFormatting.BLUE, ChatFormatting.BLUE, ChatFormatting.WHITE,
            ChatFormatting.BLUE, ChatFormatting.WHITE, ChatFormatting.WHITE, ChatFormatting.BLUE, ChatFormatting.WHITE, ChatFormatting.WHITE, ChatFormatting.BLUE,
            ChatFormatting.RED, ChatFormatting.WHITE, ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY,
            ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY,
            ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY};
    private static final int SANIC_MILLIS_PER_STEP = 50;

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<Component> lines = event.getToolTip();
        String description = stack.getDescriptionId() + ".tooltip";
        if (description.contains(Reforge.MOD_ID) && I18n.exists(description)) {
            lines.add(1, new TranslatableComponent(description).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
        if (stack.getItem() instanceof InfinitySwordItem) {
            String damage = I18n.get("attribute.name.generic.attack_damage");
            lines.replaceAll(line -> line.getString().contains(damage)
                    ? new TextComponent(" +").withStyle(ChatFormatting.BLUE).append(moving(I18n.get("tip.avaritia.infinity"), RAINBOW, MILLIS_PER_STEP)).append(" " + damage)
                    : line);
        }
        if (stack.getItem() == Reforge.INFINITY_BOOTS.get()) {
            lines.add(new TextComponent(""));
            lines.add(new TextComponent("+").withStyle(ChatFormatting.BLUE)
                    .append(moving("SANIC", SANIC, SANIC_MILLIS_PER_STEP).withStyle(ChatFormatting.ITALIC))
                    .append(new TranslatableComponent("tip.avaritia.speed")));
        }
    }

    private static MutableComponent moving(String text, ChatFormatting[] colors, int millisPerStep) {
        int offset = (int) (Util.getMillis() / millisPerStep % colors.length);
        MutableComponent result = new TextComponent("");
        for (int index = 0; index < text.length(); index++) {
            result.append(new TextComponent(text.substring(index, index + 1)).withStyle(colors[(index + colors.length - offset) % colors.length]));
        }
        return result;
    }
}
