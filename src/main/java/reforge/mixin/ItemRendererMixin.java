package reforge.mixin;

import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import reforge.client.CosmicRenderer;

@Mixin(ItemRenderer.class)
abstract class ItemRendererMixin {
    private static final String IN_SLOT = "renderGuiItem(Lnet/minecraft/world/item/ItemStack;IILnet/minecraft/client/resources/model/BakedModel;)V";

    /** The game doesn't tell what draws the item where it is. */
    @Inject(method = IN_SLOT, at = @At("HEAD"))
    private void enterSlot(ItemStack stack, int x, int y, BakedModel model, CallbackInfo info) {
        CosmicRenderer.inGui = true;
    }

    @Inject(method = IN_SLOT, at = @At("RETURN"))
    private void leaveSlot(ItemStack stack, int x, int y, BakedModel model, CallbackInfo info) {
        CosmicRenderer.inGui = false;
    }
}
