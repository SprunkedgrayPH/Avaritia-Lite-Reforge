package reforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import reforge.BlackHole;
import reforge.Reforge;

/** A perfectly black ball with a soft dark edge that always faces the player. */
public class BlackHoleRenderer<T extends Entity & BlackHole> extends EntityRenderer<T, BlackHoleRenderer.State> {
    static class State extends EntityRenderState {
        float diameter;
        float centerHeight;
        int argb;
        boolean hasEyes;
        boolean blinking;
    }

    private static final Identifier HALO = Identifier.fromNamespaceAndPath(Reforge.MOD_ID, "textures/entity/void_halo.png");
    private static final int SEGMENTS = 48;

    public BlackHoleRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(T hole, Frustum frustum, double cameraX, double cameraY, double cameraZ, float partialTick) {
        return true;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T hole, State state, float partialTick) {
        super.extractRenderState(hole, state, partialTick);
        int shade = (int) (hole.whiteness(partialTick) * 255.0F);
        state.argb = ARGB.color(shade, shade, shade);
        state.diameter = hole.diameter(partialTick);
        state.centerHeight = hole.centerHeight(partialTick);
        state.hasEyes = hole.hasEyes();
        state.blinking = hole.tickCount % 80 < 4;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        float diameter = state.diameter;
        int argb = state.argb;
        pose.pushPose();
        pose.translate(0.0F, state.centerHeight, 0.0F);
        pose.pushPose();
        pose.rotate(camera.orientation);
        float reach = 0.58F * diameter;
        collector.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(HALO), (corner, halo) -> {
            Cosmic.corner(halo, corner, -reach, -reach, 0.0F, argb, 0.0F, 1.0F);
            Cosmic.corner(halo, corner, reach, -reach, 0.0F, argb, 1.0F, 1.0F);
            Cosmic.corner(halo, corner, reach, reach, 0.0F, argb, 1.0F, 0.0F);
            Cosmic.corner(halo, corner, -reach, reach, 0.0F, argb, 0.0F, 0.0F);
        });
        pose.popPose();

        collector.order(1).submitCustomGeometry(pose, CosmicRenderType.VOID, (center, ball) -> {
            for (int ring = 0; ring < SEGMENTS / 2; ring++) {
                for (int segment = 0; segment < SEGMENTS; segment++) {
                    point(ball, center, diameter / 2.0F, ring, segment, argb);
                    point(ball, center, diameter / 2.0F, ring + 1, segment, argb);
                    point(ball, center, diameter / 2.0F, ring + 1, segment + 1, argb);
                    point(ball, center, diameter / 2.0F, ring, segment + 1, argb);
                }
            }
        });
        if (state.hasEyes) {
            boolean blinking = state.blinking;
            pose.rotate(camera.orientation);
            collector.order(2).submitCustomGeometry(pose, CosmicRenderType.VOID, (center, eyes) -> {
                drawEye(eyes, center, -0.16F * diameter, diameter, blinking);
                drawEye(eyes, center, 0.16F * diameter, diameter, blinking);
            });
        }
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }

    private static void drawEye(VertexConsumer consumer, PoseStack.Pose matrix, float x, float diameter, boolean blinking) {
        float halfWidth = 0.05F * diameter;
        float halfHeight = blinking ? 0.01F * diameter : 0.09F * diameter;
        float y = 0.05F * diameter;
        float z = 0.51F * diameter;
        consumer.addVertex(matrix, x - halfWidth, y - halfHeight, z).setColor(0xFFFFFFFF);
        consumer.addVertex(matrix, x + halfWidth, y - halfHeight, z).setColor(0xFFFFFFFF);
        consumer.addVertex(matrix, x + halfWidth, y + halfHeight, z).setColor(0xFFFFFFFF);
        consumer.addVertex(matrix, x - halfWidth, y + halfHeight, z).setColor(0xFFFFFFFF);
    }

    private static void point(VertexConsumer consumer, PoseStack.Pose matrix, float radius, int ring, int segment, int argb) {
        float down = Mth.TWO_PI * ring / SEGMENTS;
        float around = Mth.TWO_PI * segment / SEGMENTS;
        consumer.addVertex(matrix, radius * Mth.sin(down) * Mth.cos(around), radius * Mth.cos(down), radius * Mth.sin(down) * Mth.sin(around)).setColor(argb);
    }
}
