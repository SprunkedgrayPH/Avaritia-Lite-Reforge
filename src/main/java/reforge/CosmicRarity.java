package reforge;

import java.util.function.UnaryOperator;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.Rarity;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;

/** The red names of the best items. Added to the game by META-INF/enumextensions.json. */
public final class CosmicRarity {
    public static final EnumProxy<Rarity> PROXY = new EnumProxy<>(Rarity.class, -1, Reforge.MOD_ID + ":cosmic",
            (UnaryOperator<Style>) style -> style.withColor(ChatFormatting.RED));

    private CosmicRarity() {
    }
}
