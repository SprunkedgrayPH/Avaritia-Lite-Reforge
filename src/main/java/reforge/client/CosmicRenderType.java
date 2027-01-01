package reforge.client;

import java.util.function.Function;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import reforge.Reforge;

/** Extends RenderType only to reach its protected building blocks. */
abstract class CosmicRenderType extends RenderType {
    private static final ResourceLocation STARS = new ResourceLocation(Reforge.MOD_ID, "textures/misc/stars.png");

    /** Draws the starfield where the given mask texture is white. */
    static final Function<ResourceLocation, RenderType> COSMIC = Util.memoize(mask ->
            create(Reforge.MOD_ID + ":cosmic", DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS, 256, false, false,
                    CompositeState.builder()
                            .setShaderState(new ShaderStateShard(() -> CosmicRenderer.shader))
                            .setTextureState(MultiTextureStateShard.builder().add(mask, false, false).add(STARS, false, false).build())
                            .setCullState(NO_CULL)
                            .setDepthTestState(LEQUAL_DEPTH_TEST)
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .setLightmapState(LIGHTMAP)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false)));

    /** Adds light on top of what is already there. */
    static final Function<ResourceLocation, RenderType> GLOW = Util.memoize(texture ->
            create(Reforge.MOD_ID + ":glow", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, true,
                    CompositeState.builder()
                            .setShaderState(RENDERTYPE_EYES_SHADER)
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setCullState(NO_CULL)
                            .setTransparencyState(LIGHTNING_TRANSPARENCY)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false)));

    /** Always fully lit, and see-through where the texture is. */
    static final Function<ResourceLocation, RenderType> BRIGHT = Util.memoize(texture ->
            create(Reforge.MOD_ID + ":bright", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, true, true,
                    CompositeState.builder()
                            .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setLightmapState(LIGHTMAP)
                            .setOverlayState(OVERLAY)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false)));

    /** A solid colour with no light or shade, seen from inside as well as outside. */
    static final RenderType VOID = create(Reforge.MOD_ID + ":void", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 4096, false, false,
            CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setCullState(NO_CULL).createCompositeState(false));

    private CosmicRenderType() {
        super("", DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { });
    }
}
