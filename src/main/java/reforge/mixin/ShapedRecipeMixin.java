package reforge.mixin;

import com.google.gson.JsonObject;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.nbt.TagParser;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.ShapedRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import reforge.ExtremeTableMenu;
import reforge.InfinityPickaxeItem;

@Mixin(ShapedRecipe.class)
abstract class ShapedRecipeMixin {
    /** Lets ordinary shaped recipes be up to 9x9. The big ones only fit in the Extreme Crafting Table. */
    @ModifyExpressionValue(method = "patternFromJson", at = @At(value = "CONSTANT", args = "intValue=3"))
    private static int allowBigPatterns(int limit) {
        return Math.max(limit, ExtremeTableMenu.GRID_SIZE);
    }

    /** The game itself can't craft enchanted items. */
    @ModifyReturnValue(method = "itemStackFromJson", at = @At("RETURN"))
    private static ItemStack addFortune(ItemStack result, JsonObject json) throws CommandSyntaxException {
        if (result.getItem() instanceof InfinityPickaxeItem && json.has("nbt")) {
            result.setTag(TagParser.parseTag(GsonHelper.getAsJsonObject(json, "nbt").toString()));
        }
        return result;
    }
}
