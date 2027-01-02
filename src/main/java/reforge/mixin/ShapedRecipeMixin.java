package reforge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.world.item.crafting.ShapedRecipePattern;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import reforge.ExtremeTableMenu;

@Mixin(ShapedRecipePattern.Data.class)
abstract class ShapedRecipeMixin {
    /** Lets ordinary shaped recipes be up to 9x9. The big ones only fit in the Extreme Crafting Table. This is the check in PATTERN_CODEC. */
    @ModifyExpressionValue(method = "lambda$static$0", at = @At(value = "CONSTANT", args = "intValue=3"))
    private static int allowBigPatterns(int limit) {
        return Math.max(limit, ExtremeTableMenu.GRID_SIZE);
    }
}
