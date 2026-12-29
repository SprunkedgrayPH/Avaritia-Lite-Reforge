package reforge.client;

import java.util.Set;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.registries.ForgeRegistries;
import reforge.Reforge;

/**
 * Draws an item in layers: a dark halo for some, then its normal picture ("name_base"), then for Infinity items the
 * starfield wherever the mask ("name_mask") is white.
 */
public class CosmicRenderer extends BlockEntityWithoutLevelRenderer {
    public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
        private CosmicRenderer renderer;

        @Override
        public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (renderer == null) {
                renderer = new CosmicRenderer();
            }
            return renderer;
        }
    };

    static final Set<String> COSMIC_ITEMS = Set.of("infinity_catalyst", "infinity_ingot", "infinity_sword", "infinity_bow",
            "infinity_pickaxe", "infinity_shovel", "infinity_axe", "infinity_hoe");
    private static final Set<String> HALO_ITEMS = Set.of("infinity_catalyst", "infinity_ingot");
    static final ResourceLocation HALO_MODEL = model("halo");

    static ShaderInstance shader;

    private CosmicRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    static ResourceLocation model(String name) {
        return new ResourceLocation(Reforge.MOD_ID, "item/" + name);
    }

    static boolean isCosmic(Item item) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        return id.getNamespace().equals(Reforge.MOD_ID) && COSMIC_ITEMS.contains(id.getPath());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft minecraft = Minecraft.getInstance();
        String name = ForgeRegistries.ITEMS.getKey(stack.getItem()).getPath();
        boolean inGui = context == ItemDisplayContext.GUI;

        if (inGui && (HALO_ITEMS.contains(name) || name.endsWith("_singularity"))) {
            pose.pushPose();
            pose.translate(-0.3F, -0.3F, -0.6F);
            pose.scale(1.6F, 1.6F, 1.0F);
            draw(model("halo"), Sheets.translucentCullBlockSheet(), stack, pose, buffers, light, overlay);
            pose.popPose();
        }
        draw(model(name + "_base"), Sheets.cutoutBlockSheet(), stack, pose, buffers, light, overlay);
        if (!COSMIC_ITEMS.contains(name)) {
            return;
        }

        // In the world the stars stay put while the player turns, as if the item were a window into space.
        boolean inWorld = !inGui && minecraft.player != null;
        shader.safeGetUniform("yaw").set(inWorld ? (float) Math.toRadians(minecraft.player.getYRot()) : 0.0F);
        shader.safeGetUniform("pitch").set(inWorld ? (float) -Math.toRadians(minecraft.player.getXRot()) : 0.0F);
        shader.safeGetUniform("externalScale").set(inGui ? 100.0F : 1.0F);
        shader.safeGetUniform("time").set((System.currentTimeMillis() % 20_000_000L) / 50.0F);
        draw(model(name + "_mask"), CosmicRenderType.COSMIC, stack, pose, buffers, light, overlay);
    }

    private static void draw(ResourceLocation modelLocation, RenderType type, ItemStack stack, PoseStack pose, MultiBufferSource buffers,
                             int light, int overlay) {
        Minecraft minecraft = Minecraft.getInstance();
        BakedModel model = minecraft.getModelManager().getModel(modelLocation);
        minecraft.getItemRenderer().renderModelLists(model, stack, light, overlay, pose, buffers.getBuffer(type));
        // Each pass has to be on screen before the next one draws over it.
        if (buffers instanceof MultiBufferSource.BufferSource source) {
            source.endBatch(type);
        }
    }
}
