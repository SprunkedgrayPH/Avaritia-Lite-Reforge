package reforge.mixin;

import net.minecraft.client.renderer.EntityBlockRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import reforge.client.CosmicRenderer;

/** This version of Fabric has nothing for items that draw themselves. */
@Mixin(EntityBlockRenderer.class)
abstract class EntityBlockRendererMixin {
    @Inject(method = "renderByItem", at = @At("HEAD"), cancellable = true)
    private void drawOurItem(ItemStack stack, CallbackInfo info) {
        if (CosmicRenderer.draws(stack.getItem())) {
            CosmicRenderer.render(stack);
            info.cancel();
        }
    }
}
