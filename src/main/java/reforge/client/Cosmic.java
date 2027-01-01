package reforge.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.CompiledShaderProgram;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.client.renderer.ShaderProgram;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import reforge.Reforge;

/** The starfield shader, and small drawing helpers for everything that uses it. */
final class Cosmic {
    static final ShaderProgram SHADER = new ShaderProgram(ResourceLocation.fromNamespaceAndPath(Reforge.MOD_ID, "core/cosmic"),
            DefaultVertexFormat.BLOCK, ShaderDefines.EMPTY);

    private Cosmic() {
    }

    /** Whatever uses the starfield has to be drawn right after this, before something else changes the settings. */
    static void prepareShader(boolean inGui, float opacity) {
        CompiledShaderProgram shader = Minecraft.getInstance().getShaderManager().getProgram(SHADER);
        if (shader == null) {
            return;
        }
        // In the world the stars stay put while the player turns, as if the item were a window into space.
        Player player = Minecraft.getInstance().player;
        boolean inWorld = !inGui && player != null;
        shader.safeGetUniform("yaw").set(inWorld ? (float) Math.toRadians(player.getYRot()) : 0.0F);
        shader.safeGetUniform("pitch").set(inWorld ? (float) -Math.toRadians(player.getXRot()) : 0.0F);
        shader.safeGetUniform("externalScale").set(inGui ? 100.0F : 1.0F);
        shader.safeGetUniform("time").set((System.currentTimeMillis() % 20_000_000L) / 50.0F);
        shader.safeGetUniform("opacity").set(opacity);
    }

    static void corner(VertexConsumer consumer, PoseStack pose, float x, float y, float z, int argb, float u, float v) {
        consumer.addVertex(pose.last(), x, y, z).setColor(argb).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0.0F, 0.0F, 1.0F);
    }

    /** Each layer has to be on screen before the next one draws over it. */
    static void finish(MultiBufferSource buffers, RenderType type) {
        if (buffers instanceof MultiBufferSource.BufferSource source) {
            source.endBatch(type);
        }
    }
}
