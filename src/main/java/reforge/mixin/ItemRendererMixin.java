package reforge.mixin;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.ItemTransforms;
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
    /** This version doesn't tell a mod's renderer where the item is. */
    @Inject(method = "render", at = @At("HEAD"))
    private void rememberPlace(ItemStack stack, ItemTransforms.TransformType place, boolean leftHand, PoseStack pose, MultiBufferSource buffers, int light, int overlay,
            BakedModel model, CallbackInfo info) {
        CosmicRenderer.inGui = place == ItemTransforms.TransformType.GUI;
    }
}
