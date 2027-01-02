package reforge.client;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import reforge.AreaMode;
import reforge.HeavenArrow;
import reforge.Reforge;

public class ClientSetup implements ClientModInitializer {
    private record SingularityColors(int inner, int outer) {
    }

    private static final Map<String, SingularityColors> SINGULARITY_COLORS = Map.of(
            "iron", new SingularityColors(0xBFBFBF, 0x7F7F7F),
            "copper", new SingularityColors(0xE47200, 0x89511A),
            "golden", new SingularityColors(0xE8EF23, 0xDBA213),
            "lapis", new SingularityColors(0x5A82E2, 0x224BAF),
            "redstone", new SingularityColors(0xDF0000, 0x900000),
            "nether_quartz", new SingularityColors(0xEEEBE6, 0x94867D),
            "amethyst", new SingularityColors(0xC890F0, 0x6B3FA0),
            "diamond", new SingularityColors(0x8FF5EC, 0x2A9D96),
            "emerald", new SingularityColors(0x3FE07A, 0x0F7A3A),
            "netherite", new SingularityColors(0x6B5F63, 0x2F282B));

    @Override
    public void onInitializeClient() {
        MenuScreens.register(Reforge.EXTREME_TABLE_MENU.get(), ExtremeTableScreen::new);
        MenuScreens.register(Reforge.NEUTRON_COLLECTOR_MENU.get(), MachineScreen::new);
        MenuScreens.register(Reforge.COMPRESSOR_MENU.get(), MachineScreen::new);

        EntityRendererRegistry.register(Reforge.HEAVEN_ARROW.get(), HeavenArrowRenderer::new);
        EntityRendererRegistry.register(Reforge.ENDEST_PEARL_ENTITY.get(), ThrownItemRenderer::new);
        EntityRendererRegistry.register(Reforge.GAPING_VOID.get(), BlackHoleRenderer::new);
        EntityRendererRegistry.register(Reforge.PET_BLACK_HOLE_ENTITY.get(), BlackHoleRenderer::new);

        for (Supplier<Item> tool : List.of(Reforge.INFINITY_PICKAXE, Reforge.INFINITY_SHOVEL)) {
            ItemProperties.register(tool.get(), ResourceLocation.fromNamespaceAndPath(Reforge.MOD_ID, "area_mode"),
                    (stack, level, entity, seed) -> AreaMode.isOn(stack) ? 1.0F : 0.0F);
        }
        SINGULARITY_COLORS.forEach((material, colors) ->
                ColorProviderRegistry.ITEM.register((stack, layer) -> 0xFF000000 | (layer == 0 ? colors.outer() : colors.inner()), Reforge.SINGULARITIES.get(material).get()));

        CoreShaderRegistrationCallback.EVENT.register(context ->
                context.register(ResourceLocation.fromNamespaceAndPath(Reforge.MOD_ID, "cosmic"), DefaultVertexFormat.BLOCK, shader -> CosmicRenderer.shader = shader));
        ModelLoadingPlugin.register(context -> context.addModels(CosmicRenderer.models()));
        for (Item item : CosmicRenderer.items()) {
            BuiltinItemRendererRegistry.INSTANCE.register(item, CosmicRenderer::render);
        }
        ArmorRenderer.register(InfinityArmorModel::render, Reforge.INFINITY_HELMET.get(), Reforge.INFINITY_BREASTPLATE.get(),
                Reforge.INFINITY_LEGGINGS.get(), Reforge.INFINITY_BOOTS.get());
        ItemTooltipCallback.EVENT.register(Tooltips::add);
    }

    private static class HeavenArrowRenderer extends ArrowRenderer<HeavenArrow> {
        private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Reforge.MOD_ID, "textures/entity/heaven_arrow.png");

        HeavenArrowRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(HeavenArrow arrow) {
            return TEXTURE;
        }

        /** It glows in the dark. */
        @Override
        protected int getBlockLightLevel(HeavenArrow arrow, BlockPos pos) {
            return 15;
        }
    }
}
