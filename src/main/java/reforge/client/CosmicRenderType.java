package reforge.client;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;
import reforge.Reforge;

/** Extends RenderType only to reach its protected building blocks. */
abstract class CosmicRenderType extends RenderType {
    /** Draws the starfield where the given mask texture is white. */
    static final Function<ResourceLocation, RenderType> COSMIC = remember(mask ->
            create(Reforge.MOD_ID + ":cosmic", DefaultVertexFormat.BLOCK, GL11.GL_QUADS, 256, false, false,
                    CompositeState.builder()
                            .setTextureState(new TextureStateShard(mask, false, false))
                            .setTexturingState(new TexturingStateShard(Reforge.MOD_ID + ":cosmic", CosmicShader::start, CosmicShader::stop))
                            .setCullState(NO_CULL)
                            .setDepthTestState(LEQUAL_DEPTH_TEST)
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .setLightmapState(LIGHTMAP)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false)));
    /** Adds light on top of what is already there. */
    static final Function<ResourceLocation, RenderType> GLOW = remember(texture ->
            create(Reforge.MOD_ID + ":glow", DefaultVertexFormat.NEW_ENTITY, GL11.GL_QUADS, 256, false, true,
                    CompositeState.builder()
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setCullState(NO_CULL)
                            .setTransparencyState(LIGHTNING_TRANSPARENCY)
                            .setFogState(BLACK_FOG)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false)));
    /** Always fully lit, and see-through where the texture is. */
    static final Function<ResourceLocation, RenderType> BRIGHT = remember(texture ->
            create(Reforge.MOD_ID + ":bright", DefaultVertexFormat.NEW_ENTITY, GL11.GL_QUADS, 256, true, true,
                    CompositeState.builder()
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .setAlphaState(DEFAULT_ALPHA)
                            .setCullState(NO_CULL)
                            .setLightmapState(LIGHTMAP)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false)));
    /** A solid colour with no light or shade, seen from inside as well as outside. */
    static final RenderType VOID = create(Reforge.MOD_ID + ":void", DefaultVertexFormat.POSITION_COLOR, GL11.GL_QUADS, 4096, false, false,
            CompositeState.builder().setCullState(NO_CULL).setFogState(NO_FOG).createCompositeState(false));

    private CosmicRenderType() {
        super("", DefaultVertexFormat.BLOCK, GL11.GL_QUADS, 0, false, false, () -> { }, () -> { });
    }

    /** Makes each one only once. */
    private static Function<ResourceLocation, RenderType> remember(Function<ResourceLocation, RenderType> maker) {
        Map<ResourceLocation, RenderType> made = new HashMap<>();
        return texture -> made.computeIfAbsent(texture, maker);
    }
}
