package reforge.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.opengl.GL11;
import reforge.InfinityBowItem;
import reforge.MatterClusterItem;
import reforge.Reforge;
import reforge.Registered;

/**
 * Draws an item in layers: a halo behind some when they are in a slot, then the normal picture ("name_base"), then for
 * cosmic items the starfield wherever the mask ("name_mask") is white.
 */
public final class CosmicRenderer {
    /** Size is in pixels past each edge of the slot. A pulsing item also has a jittering ghost of itself behind it. */
    static class Halo {
        final String texture;
        final int argb;
        final int size;
        final boolean pulses;

        Halo(String texture, int argb, int size, boolean pulses) {
            this.texture = texture;
            this.argb = argb;
            this.size = size;
            this.pulses = pulses;
        }
    }

    private static final Halo SINGULARITY_HALO = new Halo("halo", 0xFF000000, 4, false);
    static final Map<String, Halo> HALOS = ImmutableMap.<String, Halo>builder()
            .put("neutron_pile", new Halo("halonoise", 0x33FFFFFF, 8, false))
            .put("neutronium_nugget", new Halo("halonoise", 0x4DFFFFFF, 8, false))
            .put("neutronium_ingot", new Halo("halonoise", 0x99FFFFFF, 8, false))
            .put("infinity_catalyst", new Halo("halo", 0xFF000000, 10, true))
            .put("infinity_ingot", new Halo("halo", 0xFF000000, 10, true))
            .put("endest_pearl", new Halo("halo", 0xFF000000, 4, true))
            .build();
    static final Set<String> COSMIC_MODELS = ImmutableSet.of("infinity_sword", "infinity_bow", "infinity_bow_pulling_0", "infinity_bow_pulling_1",
            "infinity_bow_pulling_2", "infinity_helmet", "infinity_breastplate", "infinity_leggings", "infinity_boots", "matter_cluster",
            "matter_cluster_full");
    private static final Set<String> PLAIN_MODELS = ImmutableSet.of("singularity", "neutron_pile", "neutronium_nugget", "neutronium_ingot", "infinity_catalyst",
            "infinity_ingot", "endest_pearl");

    private static final Set<Item> ITEMS = Reforge.ITEMS.getEntries().stream().filter(item -> {
        String name = item.getId().getPath();
        return PLAIN_MODELS.contains(name) || COSMIC_MODELS.contains(name) || name.endsWith("_singularity");
    }).map(Registered::get).collect(Collectors.toSet());

    /** Whether the item that is drawn next is in a slot. */
    public static boolean inGui;

    private static final Random RANDOM = new Random();

    private CosmicRenderer() {
    }

    /** Every item drawn by this class. */
    public static boolean draws(Item item) {
        return ITEMS.contains(item);
    }

    static List<ModelResourceLocation> models() {
        List<ModelResourceLocation> models = new ArrayList<>();
        PLAIN_MODELS.forEach(name -> models.add(modelFile(name + "_base")));
        COSMIC_MODELS.forEach(name -> models.add(modelFile(name + "_base")));
        COSMIC_MODELS.forEach(name -> models.add(modelFile(name + "_mask")));
        return models;
    }

    /** The game looks for these in the same folder as the models of items. */
    private static ModelResourceLocation modelFile(String name) {
        return new ModelResourceLocation(new ResourceLocation(Reforge.MOD_ID, name), "inventory");
    }

    static ResourceLocation model(String name) {
        return new ResourceLocation(Reforge.MOD_ID, "item/" + name);
    }

    public static void render(ItemStack stack) {
        String name = Registry.ITEM.getKey(stack.getItem()).getPath();
        boolean isSingularity = name.endsWith("_singularity");
        float opacity = 1.0F;
        String modelName = name;
        if (isSingularity) {
            modelName = "singularity";
        } else if (stack.getItem() instanceof InfinityBowItem) {
            modelName = name + pullSuffix(stack);
        } else if (stack.getItem() instanceof MatterClusterItem) {
            opacity = Math.min(1.0F, MatterClusterItem.countItems(stack) / (float) MatterClusterItem.FULL_LOOK);
            modelName = opacity == 1.0F ? name + "_full" : name;
        }

        Halo halo = isSingularity ? SINGULARITY_HALO : HALOS.get(name);
        if (inGui && halo != null) {
            drawSprite(halo.texture, halo.argb, halo.size / 16.0F, 0.0F);
            if (halo.pulses) {
                float growth = (float) (RANDOM.nextGaussian() * 0.15 - 0.05) / 2.0F;
                drawSprite(name, 0x99FFFFFF, growth, 0.3F);
            }
        }
        String base = modelName + "_base";
        if (inGui) {
            Layers.unshaded(() -> drawModel(base, stack));
        } else {
            drawModel(base, stack);
        }
        if (COSMIC_MODELS.contains(modelName)) {
            String mask = modelName + "_mask";
            Layers.stars(inGui, opacity, () -> drawModel(mask, stack));
        }
    }

    /** Only the player drawing the bow knows how far it is drawn. */
    private static String pullSuffix(ItemStack bow) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            for (Player player : minecraft.level.players()) {
                if (player.isUsingItem() && player.getUseItem() == bow) {
                    int pulledTicks = InfinityBowItem.DRAW_TICKS - player.getUseItemRemainingTicks();
                    return "_pulling_" + Math.min(2, pulledTicks * 3 / InfinityBowItem.DRAW_TICKS);
                }
            }
        }
        return "";
    }

    private static void drawModel(String name, ItemStack stack) {
        Minecraft minecraft = Minecraft.getInstance();
        BakedModel model = minecraft.getModelManager().getModel(modelFile(name));
        Tesselator tessellator = Tesselator.getInstance();
        tessellator.getBuilder().begin(GL11.GL_QUADS, DefaultVertexFormat.BLOCK_NORMALS);
        // No side and no block state: that is how the game asks for an item's picture.
        minecraft.getItemRenderer().renderQuadList(tessellator.getBuilder(), model.getQuads(null, null, RANDOM), -1, stack);
        tessellator.end();
    }

    /** Draws a flat item texture over the slot, growing it by the given share of the slot on every side. */
    private static void drawSprite(String texture, int argb, float growth, float depth) {
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas().getSprite(model(texture));
        float low = -growth;
        float high = 1.0F + growth;
        Layers.bright(() -> {
            BufferBuilder builder = Tesselator.getInstance().getBuilder();
            builder.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            corner(builder, low, low, depth, argb, sprite.getU0(), sprite.getV1());
            corner(builder, high, low, depth, argb, sprite.getU1(), sprite.getV1());
            corner(builder, high, high, depth, argb, sprite.getU1(), sprite.getV0());
            corner(builder, low, high, depth, argb, sprite.getU0(), sprite.getV0());
            Tesselator.getInstance().end();
        });
    }

    static void corner(BufferBuilder builder, float x, float y, float z, int argb, float u, float v) {
        tint(builder.vertex(x, y, z).uv(u, v), argb).endVertex();
    }

    static BufferBuilder tint(BufferBuilder vertex, int argb) {
        return vertex.color(argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24);
    }
}
