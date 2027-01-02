package reforge.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;

import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.ClippingHelperImpl;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.Entity;
import net.minecraft.client.renderer.Matrix4f;
import reforge.BlackHole;
import reforge.Reforge;

/** A perfectly black ball with a soft dark edge that always faces the player. */
public class BlackHoleRenderer<T extends Entity & BlackHole> extends EntityRenderer<T> {
    private static final ResourceLocation HALO = new ResourceLocation(Reforge.MOD_ID, "textures/entity/void_halo.png");
    private static final int SEGMENTS = 48;

    public BlackHoleRenderer(EntityRendererManager manager) {
        super(manager);
    }

    @Override
    public boolean shouldRender(T hole, ClippingHelperImpl frustum, double cameraX, double cameraY, double cameraZ) {
        return true;
    }

    @Override
    public void render(T hole, float yaw, float partialTick, MatrixStack pose, IRenderTypeBuffer buffers, int light) {
        float diameter = hole.diameter(partialTick);
        int shade = (int) (hole.whiteness(partialTick) * 255.0F);
        int argb = 0xFF000000 | shade << 16 | shade << 8 | shade;

        pose.pushPose();
        pose.translate(0.0F, hole.centerHeight(partialTick), 0.0F);
        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        RenderType haloType = CosmicRenderType.BRIGHT.apply(HALO);
        IVertexBuilder halo = buffers.getBuffer(haloType);
        float reach = 0.58F * diameter;
        CosmicRenderer.corner(halo, pose, -reach, -reach, 0.0F, argb, 0.0F, 1.0F);
        CosmicRenderer.corner(halo, pose, reach, -reach, 0.0F, argb, 1.0F, 1.0F);
        CosmicRenderer.corner(halo, pose, reach, reach, 0.0F, argb, 1.0F, 0.0F);
        CosmicRenderer.corner(halo, pose, -reach, reach, 0.0F, argb, 0.0F, 0.0F);
        CosmicRenderer.finish(buffers, haloType);
        pose.popPose();

        IVertexBuilder ball = buffers.getBuffer(CosmicRenderType.VOID);
        Matrix4f matrix = pose.last().pose();
        for (int ring = 0; ring < SEGMENTS / 2; ring++) {
            for (int segment = 0; segment < SEGMENTS; segment++) {
                point(ball, matrix, diameter / 2.0F, ring, segment, argb);
                point(ball, matrix, diameter / 2.0F, ring + 1, segment, argb);
                point(ball, matrix, diameter / 2.0F, ring + 1, segment + 1, argb);
                point(ball, matrix, diameter / 2.0F, ring, segment + 1, argb);
            }
        }
        if (hole.hasEyes()) {
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            boolean blinking = hole.tickCount % 80 < 4;
            drawEye(ball, pose.last().pose(), -0.16F * diameter, diameter, blinking);
            drawEye(ball, pose.last().pose(), 0.16F * diameter, diameter, blinking);
        }
        CosmicRenderer.finish(buffers, CosmicRenderType.VOID);
        pose.popPose();
        super.render(hole, yaw, partialTick, pose, buffers, light);
    }

    private static void drawEye(IVertexBuilder consumer, Matrix4f matrix, float x, float diameter, boolean blinking) {
        float halfWidth = 0.05F * diameter;
        float halfHeight = blinking ? 0.01F * diameter : 0.09F * diameter;
        float y = 0.05F * diameter;
        float z = -0.51F * diameter;
        CosmicRenderer.tint(consumer.vertex(matrix, x - halfWidth, y - halfHeight, z), 0xFFFFFFFF).endVertex();
        CosmicRenderer.tint(consumer.vertex(matrix, x + halfWidth, y - halfHeight, z), 0xFFFFFFFF).endVertex();
        CosmicRenderer.tint(consumer.vertex(matrix, x + halfWidth, y + halfHeight, z), 0xFFFFFFFF).endVertex();
        CosmicRenderer.tint(consumer.vertex(matrix, x - halfWidth, y + halfHeight, z), 0xFFFFFFFF).endVertex();
    }

    private static void point(IVertexBuilder consumer, Matrix4f matrix, float radius, int ring, int segment, int argb) {
        float down = (float) (Math.PI * 2.0) * ring / SEGMENTS;
        float around = (float) (Math.PI * 2.0) * segment / SEGMENTS;
        CosmicRenderer.tint(consumer.vertex(matrix, radius * MathHelper.sin(down) * MathHelper.cos(around), radius * MathHelper.cos(down), radius * MathHelper.sin(down) * MathHelper.sin(around)), argb).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(T hole) {
        return HALO;
    }
}
