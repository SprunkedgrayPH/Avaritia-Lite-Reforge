package reforge.client;

import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import java.util.List;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.Util;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.IFormattableTextComponent;
import net.minecraft.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import reforge.InfinitySwordItem;
import reforge.Reforge;

/** Adds the one-line descriptions, and the sword's moving rainbow damage and the boots' speed. */
@Mod.EventBusSubscriber(modid = Reforge.MOD_ID, value = Dist.CLIENT)
public class Tooltips {
    private static final TextFormatting[] RAINBOW = {TextFormatting.RED, TextFormatting.GOLD, TextFormatting.YELLOW, TextFormatting.GREEN,
            TextFormatting.AQUA, TextFormatting.BLUE, TextFormatting.LIGHT_PURPLE};
    private static final int MILLIS_PER_STEP = 80;
    private static final TextFormatting[] SANIC = {TextFormatting.BLUE, TextFormatting.BLUE, TextFormatting.BLUE, TextFormatting.BLUE, TextFormatting.WHITE,
            TextFormatting.BLUE, TextFormatting.WHITE, TextFormatting.WHITE, TextFormatting.BLUE, TextFormatting.WHITE, TextFormatting.WHITE, TextFormatting.BLUE,
            TextFormatting.RED, TextFormatting.WHITE, TextFormatting.GRAY, TextFormatting.GRAY, TextFormatting.GRAY, TextFormatting.GRAY, TextFormatting.GRAY,
            TextFormatting.GRAY, TextFormatting.GRAY, TextFormatting.GRAY, TextFormatting.GRAY, TextFormatting.GRAY, TextFormatting.GRAY, TextFormatting.GRAY,
            TextFormatting.GRAY, TextFormatting.GRAY, TextFormatting.GRAY, TextFormatting.GRAY};
    private static final int SANIC_MILLIS_PER_STEP = 50;

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<ITextComponent> lines = event.getToolTip();
        String description = stack.getDescriptionId() + ".tooltip";
        if (description.contains(Reforge.MOD_ID) && I18n.exists(description)) {
            lines.add(1, new TranslationTextComponent(description).withStyle(TextFormatting.DARK_GRAY, TextFormatting.ITALIC));
        }
        if (stack.getItem() instanceof InfinitySwordItem) {
            String damage = I18n.get("attribute.name.generic.attack_damage");
            lines.replaceAll(line -> line.getString().contains(damage)
                    ? new StringTextComponent(" +").withStyle(TextFormatting.BLUE).append(moving(I18n.get("tip.avaritia.infinity"), RAINBOW, MILLIS_PER_STEP)).append(" " + damage)
                    : line);
        }
        if (stack.getItem() == Reforge.INFINITY_BOOTS.get()) {
            lines.add(new StringTextComponent(""));
            lines.add(new StringTextComponent("+").withStyle(TextFormatting.BLUE)
                    .append(moving("SANIC", SANIC, SANIC_MILLIS_PER_STEP).withStyle(TextFormatting.ITALIC))
                    .append(new TranslationTextComponent("tip.avaritia.speed")));
        }
    }

    private static IFormattableTextComponent moving(String text, TextFormatting[] colors, int millisPerStep) {
        int offset = (int) (Util.getMillis() / millisPerStep % colors.length);
        IFormattableTextComponent result = new StringTextComponent("");
        for (int index = 0; index < text.length(); index++) {
            result.append(new StringTextComponent(text.substring(index, index + 1)).withStyle(colors[(index + colors.length - offset) % colors.length]));
        }
        return result;
    }
}
