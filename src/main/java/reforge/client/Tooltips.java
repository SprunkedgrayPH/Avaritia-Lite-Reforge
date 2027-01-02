package reforge.client;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Util;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import reforge.InfinitySwordItem;
import reforge.Reforge;

/** Adds the one-line descriptions, and the sword's moving rainbow damage and the boots' speed. */
final class Tooltips {
    private static final ChatFormatting[] RAINBOW = {ChatFormatting.RED, ChatFormatting.GOLD, ChatFormatting.YELLOW, ChatFormatting.GREEN,
            ChatFormatting.AQUA, ChatFormatting.BLUE, ChatFormatting.LIGHT_PURPLE};
    private static final int MILLIS_PER_STEP = 80;
    private static final ChatFormatting[] SANIC = {ChatFormatting.BLUE, ChatFormatting.BLUE, ChatFormatting.BLUE, ChatFormatting.BLUE, ChatFormatting.WHITE,
            ChatFormatting.BLUE, ChatFormatting.WHITE, ChatFormatting.WHITE, ChatFormatting.BLUE, ChatFormatting.WHITE, ChatFormatting.WHITE, ChatFormatting.BLUE,
            ChatFormatting.RED, ChatFormatting.WHITE, ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY,
            ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY,
            ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY};
    private static final int SANIC_MILLIS_PER_STEP = 50;

    private Tooltips() {
    }

    static void add(ItemStack stack, Item.TooltipContext context, TooltipFlag flag, List<Component> lines) {
        String description = stack.getItem().getDescriptionId() + ".tooltip";
        if (description.contains(Reforge.MOD_ID) && Language.getInstance().has(description)) {
            lines.add(1, Component.translatable(description).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
        if (stack.getItem() instanceof InfinitySwordItem) {
            String damage = I18n.get("attribute.name.attack_damage");
            lines.replaceAll(line -> line.getString().contains(damage)
                    ? Component.literal(" +").withStyle(ChatFormatting.BLUE).append(moving(I18n.get("tip.avaritia.infinity"), RAINBOW, MILLIS_PER_STEP)).append(" " + damage)
                    : line);
        }
        if (stack.is(Reforge.INFINITY_BOOTS.get())) {
            lines.add(Component.empty());
            lines.add(Component.literal("+").withStyle(ChatFormatting.BLUE)
                    .append(moving("SANIC", SANIC, SANIC_MILLIS_PER_STEP).withStyle(ChatFormatting.ITALIC))
                    .append(Component.translatable("tip.avaritia.speed")));
        }
    }

    private static MutableComponent moving(String text, ChatFormatting[] colors, int millisPerStep) {
        int offset = (int) (Util.getMillis() / millisPerStep % colors.length);
        MutableComponent result = Component.empty();
        for (int index = 0; index < text.length(); index++) {
            result.append(Component.literal(text.substring(index, index + 1)).withStyle(colors[(index + colors.length - offset) % colors.length]));
        }
        return result;
    }
}
