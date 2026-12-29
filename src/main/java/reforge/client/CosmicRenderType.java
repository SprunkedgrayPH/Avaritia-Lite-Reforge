package reforge.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import reforge.Reforge;

/** Extends RenderType only to reach its protected building blocks. */
abstract class CosmicRenderType extends RenderType {
    private static final ResourceLocation STARS = new ResourceLocation(Reforge.MOD_ID, "textures/misc/stars.png");

    static final RenderType COSMIC = create(Reforge.MOD_ID + ":cosmic", DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS, 256, false, false,
            CompositeState.builder()
                    .setShaderState(new ShaderStateShard(() -> CosmicRenderer.shader))
                    .setTextureState(MultiTextureStateShard.builder()
                            .add(InventoryMenu.BLOCK_ATLAS, false, false).add(STARS, false, false).build())
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setLightmapState(LIGHTMAP)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));

    private CosmicRenderType() {
        super("", DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { });
    }
}
