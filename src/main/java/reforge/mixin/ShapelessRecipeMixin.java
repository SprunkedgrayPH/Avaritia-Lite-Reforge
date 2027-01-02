package reforge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.world.item.crafting.ShapelessRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import reforge.ExtremeTableMenu;

@Mixin(ShapelessRecipe.class)
abstract class ShapelessRecipeMixin {
    /** Lets ordinary shapeless recipes fill the Extreme Crafting Table. This is the check in CODEC. */
    @ModifyExpressionValue(method = "lambda$static$0", at = @At(value = "CONSTANT", args = "intValue=9"))
    private static int allowManyIngredients(int limit) {
        return Math.max(limit, ExtremeTableMenu.GRID_SIZE * ExtremeTableMenu.GRID_SIZE);
    }
}
