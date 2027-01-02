package reforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraftforge.client.model.BakedModelWrapper;

/** Tells {@link CosmicRenderer} whether the item it draws next is in a slot. */
class ContextModel extends BakedModelWrapper<BakedModel> {
    ContextModel(BakedModel model) {
        super(model);
    }

    @Override
    public BakedModel handlePerspective(ItemTransforms.TransformType context, PoseStack pose) {
        CosmicRenderer.inGui = context == ItemTransforms.TransformType.GUI;
        return super.handlePerspective(context, pose);
    }
}
