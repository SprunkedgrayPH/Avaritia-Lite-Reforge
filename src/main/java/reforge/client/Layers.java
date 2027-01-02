package reforge.client;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

/**
 * Ways to draw something on top of the normal picture. They set OpenGL up directly and put everything back afterwards,
 * so the game never notices. The texture has to be bound before.
 */
final class Layers {
    private static final int SAVED = GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT | GL11.GL_FOG_BIT;

    private Layers() {
    }

    /** Draws the starfield where the bound texture is white, or nothing on graphics cards that can't. */
    static void stars(boolean inGui, float opacity, Runnable drawing) {
        if (!CosmicShader.isWorking()) {
            return;
        }
        overlay(() -> {
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            if (inGui) {
                brighten();
            }
            CosmicShader.start(inGui, opacity);
            drawing.run();
            CosmicShader.stop();
        });
    }

    /** Adds light on top of what is already there. */
    static void glow(Runnable drawing) {
        overlay(() -> {
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            // Fog must only dim it, not add its own colour as well.
            GL11.glFogfv(GL11.GL_FOG_COLOR, new float[]{0.0F, 0.0F, 0.0F, 1.0F});
            brighten();
            drawing.run();
        });
    }

    /** Always fully lit, and see-through where the texture is. */
    static void bright(Runnable drawing) {
        overlay(() -> {
            brighten();
            drawing.run();
        });
    }

    /** A solid colour with no light, shade or texture, seen from inside as well as outside. */
    static void solid(Runnable drawing) {
        saved(() -> {
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_FOG);
            brighten();
            drawing.run();
        });
    }

    /** The normal way, but seen from both sides. */
    static void bothSides(Runnable drawing) {
        saved(() -> {
            GL11.glDisable(GL11.GL_CULL_FACE);
            drawing.run();
        });
    }

    /** Items in slots aren't shaded. */
    static void unshaded(Runnable drawing) {
        saved(() -> {
            GL11.glDisable(GL11.GL_LIGHTING);
            drawing.run();
        });
    }

    private static void overlay(Runnable drawing) {
        saved(() -> {
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
            GL11.glDepthMask(false);
            drawing.run();
        });
    }

    private static void saved(Runnable drawing) {
        GL11.glPushAttrib(SAVED);
        drawing.run();
        GL11.glPopAttrib();
    }

    /** Leaves out the game's light, because night vision turns even full light blue in this version (MC-58177, which Forge fixes). */
    private static void brighten() {
        GL13.glActiveTexture(GL13.GL_TEXTURE1);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
    }
}
