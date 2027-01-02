package reforge.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.client.renderer.model.ItemCameraTransforms;
import net.minecraftforge.client.model.BakedModelWrapper;

/** Tells {@link CosmicRenderer} whether the item it draws next is in a slot. */
class ContextModel extends BakedModelWrapper<IBakedModel> {
    ContextModel(IBakedModel model) {
        super(model);
    }

    @Override
    public IBakedModel handlePerspective(ItemCameraTransforms.TransformType context, MatrixStack pose) {
        CosmicRenderer.inGui = context == ItemCameraTransforms.TransformType.GUI;
        return super.handlePerspective(context, pose);
    }
}
