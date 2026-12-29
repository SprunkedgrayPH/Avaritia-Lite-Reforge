package reforge.client;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import reforge.Reforge;

/** Gives Infinity items a name whose colours keep moving. */
@Mod.EventBusSubscriber(modid = Reforge.MOD_ID, value = Dist.CLIENT)
public class RainbowNames {
    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (!CosmicRenderer.isCosmic(event.getItemStack().getItem())) {
            return;
        }
        String name = event.getItemStack().getHoverName().getString();
        MutableComponent rainbow = Component.empty();
        for (int index = 0; index < name.length(); index++) {
            float hue = Mth.positiveModulo(index * 0.04F - (System.currentTimeMillis() % 3000L) / 3000.0F, 1.0F);
            int color = Mth.hsvToRgb(hue, 0.7F, 1.0F);
            rainbow.append(Component.literal(name.substring(index, index + 1)).withStyle(style -> style.withColor(color)));
        }
        event.getToolTip().set(0, rainbow);
    }
}
