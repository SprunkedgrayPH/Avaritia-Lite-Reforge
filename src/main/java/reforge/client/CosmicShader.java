package reforge.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import com.mojang.blaze3d.platform.GlStateManager;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.player.Player;
import org.apache.commons.io.IOUtils;
import org.apache.logging.log4j.LogManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import reforge.Reforge;

/** The starfield. Mods can't add shaders to this version of the game, so this one talks to OpenGL itself. */
final class CosmicShader {
    private static final ResourceLocation STARS = new ResourceLocation(Reforge.MOD_ID, "textures/misc/stars.png");
    private static final int MASK_UNIT = 0;
    private static final int LIGHT_UNIT = 2;
    private static final int STARS_UNIT = 3;

    private static int program;
    private static boolean failed;
    private static boolean inGui;
    private static float opacity;

    private CosmicShader() {
    }

    /** Applies to everything drawn from now on. */
    static void prepare(boolean gui, float visible) {
        inGui = gui;
        opacity = visible;
    }

    /** False on graphics cards that can't run it. Items then simply have no stars. */
    static boolean isWorking() {
        if (program == 0 && !failed) {
            try {
                program = link(compile(GL20.GL_VERTEX_SHADER, "cosmic.vsh"), compile(GL20.GL_FRAGMENT_SHADER, "cosmic.fsh"));
            } catch (IOException | IllegalStateException problem) {
                failed = true;
                LogManager.getLogger().error("The starfield of Avaritia won't show", problem);
            }
        }
        return !failed;
    }

    private static int compile(int type, String file) throws IOException {
        String source;
        try (Resource resource = Minecraft.getInstance().getResourceManager().getResource(new ResourceLocation(Reforge.MOD_ID, "shaders/" + file))) {
            source = IOUtils.toString(resource.getInputStream(), StandardCharsets.UTF_8);
        }
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException(file + ": " + GL20.glGetShaderInfoLog(shader, 4096));
        }
        return shader;
    }

    private static int link(int vertex, int fragment) {
        int linked = GL20.glCreateProgram();
        GL20.glAttachShader(linked, vertex);
        GL20.glAttachShader(linked, fragment);
        GL20.glLinkProgram(linked);
        if (GL20.glGetProgrami(linked, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException(GL20.glGetProgramInfoLog(linked, 4096));
        }
        return linked;
    }

    static void start() {
        GlStateManager._activeTexture(GL13.GL_TEXTURE0 + STARS_UNIT);
        Minecraft.getInstance().getTextureManager().bind(STARS);
        GlStateManager._activeTexture(GL13.GL_TEXTURE0);

        GL20.glUseProgram(program);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "mask"), MASK_UNIT);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "light"), LIGHT_UNIT);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "stars"), STARS_UNIT);
        // In the world the stars stay put while the player turns, as if the item were a window into space.
        Player player = Minecraft.getInstance().player;
        boolean inWorld = !inGui && player != null;
        set("yaw", inWorld ? (float) Math.toRadians(player.yRot) : 0.0F);
        set("pitch", inWorld ? (float) -Math.toRadians(player.xRot) : 0.0F);
        set("externalScale", inGui ? 100.0F : 1.0F);
        set("time", (System.currentTimeMillis() % 20_000_000L) / 50.0F);
        set("opacity", opacity);
        // The game uses another kind of fog, with no strength, for menus.
        set("fog", GL11.glGetInteger(GL11.GL_FOG_MODE) == GL11.GL_LINEAR ? 1.0F : 0.0F);
    }

    static void stop() {
        GL20.glUseProgram(0);
    }

    private static void set(String uniform, float value) {
        GL20.glUniform1f(GL20.glGetUniformLocation(program, uniform), value);
    }
}
