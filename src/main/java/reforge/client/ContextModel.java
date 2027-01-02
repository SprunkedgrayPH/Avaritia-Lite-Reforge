package reforge.client;

import javax.vecmath.Matrix4f;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.client.renderer.model.ItemCameraTransforms;
import net.minecraftforge.client.model.BakedModelWrapper;
import org.apache.commons.lang3.tuple.Pair;

/** Tells {@link CosmicRenderer} whether the item it draws next is in a slot. */
class ContextModel extends BakedModelWrapper<IBakedModel> {
    ContextModel(IBakedModel model) {
        super(model);
    }

    @Override
    public Pair<? extends IBakedModel, Matrix4f> handlePerspective(ItemCameraTransforms.TransformType context) {
        CosmicRenderer.inGui = context == ItemCameraTransforms.TransformType.GUI;
        return super.handlePerspective(context);
    }
}
