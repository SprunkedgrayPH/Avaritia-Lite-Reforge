package reforge.client;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.BufferBuilder;
import org.lwjgl.opengl.GL11;

import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.Entity;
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
    public boolean shouldRender(T hole, ICamera frustum, double cameraX, double cameraY, double cameraZ) {
        return true;
    }

    @Override
    public void render(T hole, double x, double y, double z, float yaw, float partialTick) {
        float diameter = hole.diameter(partialTick);
        int shade = (int) (hole.whiteness(partialTick) * 255.0F);
        int argb = 0xFF000000 | shade << 16 | shade << 8 | shade;
        BufferBuilder builder = Tessellator.getInstance().getBuilder();

        GlStateManager.pushMatrix();
        GlStateManager.translated(x, y + hole.centerHeight(partialTick), z);
        GlStateManager.pushMatrix();
        faceCamera();
        bindTexture(hole);
        Layers.bright(() -> {
            float reach = 0.58F * diameter;
            builder.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
            CosmicRenderer.corner(builder, -reach, -reach, 0.0F, argb, 0.0F, 1.0F);
            CosmicRenderer.corner(builder, reach, -reach, 0.0F, argb, 1.0F, 1.0F);
            CosmicRenderer.corner(builder, reach, reach, 0.0F, argb, 1.0F, 0.0F);
            CosmicRenderer.corner(builder, -reach, reach, 0.0F, argb, 0.0F, 0.0F);
            Tessellator.getInstance().end();
        });
        GlStateManager.popMatrix();

        Layers.solid(() -> {
            builder.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            for (int ring = 0; ring < SEGMENTS / 2; ring++) {
                for (int segment = 0; segment < SEGMENTS; segment++) {
                    point(builder, diameter / 2.0F, ring, segment, argb);
                    point(builder, diameter / 2.0F, ring + 1, segment, argb);
                    point(builder, diameter / 2.0F, ring + 1, segment + 1, argb);
                    point(builder, diameter / 2.0F, ring, segment + 1, argb);
                }
            }
            Tessellator.getInstance().end();
            if (hole.hasEyes()) {
                faceCamera();
                boolean blinking = hole.tickCount % 80 < 4;
                builder.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
                drawEye(builder, -0.16F * diameter, diameter, blinking);
                drawEye(builder, 0.16F * diameter, diameter, blinking);
                Tessellator.getInstance().end();
            }
        });
        GlStateManager.popMatrix();
        super.render(hole, x, y, z, yaw, partialTick);
    }

    private void faceCamera() {
        GlStateManager.rotatef(-entityRenderDispatcher.playerRotY, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotatef((entityRenderDispatcher.options.thirdPersonView == 2 ? -1 : 1) * entityRenderDispatcher.playerRotX, 1.0F, 0.0F, 0.0F);
    }

    private static void drawEye(BufferBuilder builder, float x, float diameter, boolean blinking) {
        float halfWidth = 0.05F * diameter;
        float halfHeight = blinking ? 0.01F * diameter : 0.09F * diameter;
        float y = 0.05F * diameter;
        float z = -0.51F * diameter;
        CosmicRenderer.tint(builder.vertex(x - halfWidth, y - halfHeight, z), 0xFFFFFFFF).endVertex();
        CosmicRenderer.tint(builder.vertex(x + halfWidth, y - halfHeight, z), 0xFFFFFFFF).endVertex();
        CosmicRenderer.tint(builder.vertex(x + halfWidth, y + halfHeight, z), 0xFFFFFFFF).endVertex();
        CosmicRenderer.tint(builder.vertex(x - halfWidth, y + halfHeight, z), 0xFFFFFFFF).endVertex();
    }

    private static void point(BufferBuilder builder, float radius, int ring, int segment, int argb) {
        float down = (float) (Math.PI * 2.0) * ring / SEGMENTS;
        float around = (float) (Math.PI * 2.0) * segment / SEGMENTS;
        CosmicRenderer.tint(builder.vertex(radius * MathHelper.sin(down) * MathHelper.cos(around), radius * MathHelper.cos(down), radius * MathHelper.sin(down) * MathHelper.sin(around)), argb).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(T hole) {
        return HALO;
    }
}
