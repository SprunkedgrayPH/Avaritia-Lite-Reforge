package reforge.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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

    /** Whether the item that is drawn next is in a slot. */
    public static boolean inGui;

    static final int FULL_BRIGHT = LightTexture.pack(15, 15);
    private static final Random RANDOM = new Random();

    private CosmicRenderer() {
    }

    /** Every item drawn by this class. */
    static List<Item> items() {
        return Reforge.ITEMS.getEntries().stream().filter(item -> {
            String name = item.getId().getPath();
            return PLAIN_MODELS.contains(name) || COSMIC_MODELS.contains(name) || name.endsWith("_singularity");
        }).map(Registered::get).collect(Collectors.toList());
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

    static void render(ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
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
            drawSprite(halo.texture, halo.argb, halo.size / 16.0F, 0.0F, pose, buffers);
            if (halo.pulses) {
                float growth = (float) (RANDOM.nextGaussian() * 0.15 - 0.05) / 2.0F;
                drawSprite(name, 0x99FFFFFF, growth, 0.3F, pose, buffers);
            }
        }
        drawModel(modelName + "_base", Sheets.cutoutBlockSheet(), stack, pose, buffers, light, overlay);
        if (COSMIC_MODELS.contains(modelName) && CosmicShader.isWorking()) {
            CosmicShader.prepare(inGui, opacity);
            drawModel(modelName + "_mask", CosmicRenderType.COSMIC.apply(InventoryMenu.BLOCK_ATLAS), stack, pose, buffers, light, overlay);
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

    private static void drawModel(String name, RenderType type, ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft minecraft = Minecraft.getInstance();
        BakedModel model = minecraft.getModelManager().getModel(modelFile(name));
        minecraft.getItemRenderer().renderModelLists(model, stack, light, overlay, pose, buffers.getBuffer(type));
        finish(buffers, type);
    }

    /** Draws a flat item texture over the slot, growing it by the given share of the slot on every side. */
    private static void drawSprite(String texture, int argb, float growth, float depth, PoseStack pose, MultiBufferSource buffers) {
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(model(texture));
        RenderType type = CosmicRenderType.BRIGHT.apply(InventoryMenu.BLOCK_ATLAS);
        VertexConsumer consumer = buffers.getBuffer(type);
        float low = -growth;
        float high = 1.0F + growth;
        corner(consumer, pose, low, low, depth, argb, sprite.getU0(), sprite.getV1());
        corner(consumer, pose, high, low, depth, argb, sprite.getU1(), sprite.getV1());
        corner(consumer, pose, high, high, depth, argb, sprite.getU1(), sprite.getV0());
        corner(consumer, pose, low, high, depth, argb, sprite.getU0(), sprite.getV0());
        finish(buffers, type);
    }

    static void corner(VertexConsumer consumer, PoseStack pose, float x, float y, float z, int argb, float u, float v) {
        tint(consumer.vertex(pose.last().pose(), x, y, z), argb).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(FULL_BRIGHT).normal(pose.last().normal(), 0.0F, 0.0F, 1.0F).endVertex();
    }

    static VertexConsumer tint(VertexConsumer vertex, int argb) {
        return vertex.color(argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24);
    }

    /** Each layer has to be on screen before the next one draws over it. */
    static void finish(MultiBufferSource buffers, RenderType type) {
        if (buffers instanceof MultiBufferSource.BufferSource) {
            MultiBufferSource.BufferSource source = (MultiBufferSource.BufferSource) buffers;
            source.endBatch(type);
        }
    }
}
