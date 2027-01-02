package reforge.client;

import javax.vecmath.Matrix4f;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraftforge.client.model.BakedModelWrapper;
import org.apache.commons.lang3.tuple.Pair;

/** Tells {@link CosmicRenderer} whether the item it draws next is in a slot. */
class ContextModel extends BakedModelWrapper<BakedModel> {
    ContextModel(BakedModel model) {
        super(model);
    }

    @Override
    public Pair<? extends BakedModel, Matrix4f> handlePerspective(ItemTransforms.TransformType context) {
        CosmicRenderer.inGui = context == ItemTransforms.TransformType.GUI;
        return super.handlePerspective(context);
    }
}
