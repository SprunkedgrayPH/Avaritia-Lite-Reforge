package reforge.client;

import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import java.util.function.Function;

import org.joml.Matrix4f;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import reforge.Reforge;

/** Our own ways to draw: the starfield, light added on top, and the plain colour of a black hole. */
final class CosmicRenderType {
    private static final Identifier STARS = Identifier.fromNamespaceAndPath(Reforge.MOD_ID, "textures/misc/stars.png");

    private static final DepthStencilState WITHOUT_WRITING = new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false);

    private static final RenderPipeline STARFIELD = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(Reforge.MOD_ID, "pipeline/cosmic"))
            .withVertexShader(Identifier.fromNamespaceAndPath(Reforge.MOD_ID, "core/cosmic"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(Reforge.MOD_ID, "core/cosmic"))
            .withSampler("Sampler0").withSampler("Sampler2").withSampler("Stars")
            .withVertexFormat(DefaultVertexFormat.ENTITY, VertexFormat.Mode.QUADS)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT)).withCull(false).withDepthStencilState(WITHOUT_WRITING)
            .build();
    private static final RenderPipeline LIGHT = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(Reforge.MOD_ID, "pipeline/glow"))
            .withVertexShader("core/entity").withFragmentShader("core/entity")
            .withShaderDefine("EMISSIVE").withShaderDefine("NO_OVERLAY").withShaderDefine("NO_CARDINAL_LIGHTING")
            .withSampler("Sampler0")
            .withVertexFormat(DefaultVertexFormat.ENTITY, VertexFormat.Mode.QUADS)
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING)).withCull(false).withDepthStencilState(WITHOUT_WRITING)
            .build();
    private static final RenderPipeline COLOR = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(Reforge.MOD_ID, "pipeline/void"))
            .withVertexShader("core/position_color").withFragmentShader("core/position_color")
            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
            .withDepthStencilState(DepthStencilState.DEFAULT).withCull(false)
            .build();

    /** Draws the starfield where the given mask texture is white. */
    static final Function<Identifier, RenderType> COSMIC = Util.memoize(mask -> starfield("cosmic", mask, false));
    /** The same for an item in a slot. */
    static final Function<Identifier, RenderType> COSMIC_IN_GUI = Util.memoize(mask -> starfield("cosmic_in_gui", mask, true));
    /** Adds light on top of what is already there. */
    static final Function<Identifier, RenderType> GLOW = Util.memoize(texture -> RenderType.create(Reforge.MOD_ID + ":glow",
            RenderSetup.builder(LIGHT).withTexture("Sampler0", texture).sortOnUpload().createRenderSetup()));
    /** A solid colour with no light or shade, seen from inside as well as outside. */
    static final RenderType VOID = RenderType.create(Reforge.MOD_ID + ":void", RenderSetup.builder(COLOR).createRenderSetup());

    private CosmicRenderType() {
    }

    static void register(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(STARFIELD);
        event.registerPipeline(LIGHT);
        event.registerPipeline(COLOR);
    }

    private static RenderType starfield(String name, Identifier mask, boolean inGui) {
        return RenderType.create(Reforge.MOD_ID + ":" + name, RenderSetup.builder(STARFIELD)
                .withTexture("Sampler0", mask).withTexture("Stars", STARS).useLightmap()
                .setTextureTransform(new TextureTransform(name, () -> settings(inGui))).createRenderSetup());
    }

    /**
     * Not a real transformation: it is the one thing a render type can hand its shader freshly for every draw, so its
     * first column carries the shader's settings.
     */
    private static Matrix4f settings(boolean inGui) {
        // In the world the stars stay put while the player turns, as if the item were a window into space.
        LocalPlayer player = Minecraft.getInstance().player;
        boolean inWorld = !inGui && player != null;
        return new Matrix4f()
                .m00(inWorld ? (float) Math.toRadians(player.getYRot()) : 0.0F)
                .m01(inWorld ? (float) -Math.toRadians(player.getXRot()) : 0.0F)
                .m02((System.currentTimeMillis() % 20_000_000L) / 50.0F)
                .m03(inGui ? 100.0F : 1.0F);
    }
}
