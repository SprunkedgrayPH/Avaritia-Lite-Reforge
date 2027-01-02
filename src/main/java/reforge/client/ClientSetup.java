package reforge.client;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.datafixers.util.Pair;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.model.ModelLoadingRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.event.client.ClientSpriteRegistryCallback;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import reforge.AreaMode;
import reforge.HeavenArrow;
import reforge.Reforge;
import reforge.Registered;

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

        for (Registered<Item> tool : List.of(Reforge.INFINITY_PICKAXE, Reforge.INFINITY_SHOVEL)) {
            ItemProperties.register(tool.get(), new ResourceLocation(Reforge.MOD_ID, "area_mode"),
                    (stack, level, entity, seed) -> AreaMode.isOn(stack) ? 1.0F : 0.0F);
        }
        SINGULARITY_COLORS.forEach((material, colors) ->
                ColorProviderRegistry.ITEM.register((stack, layer) -> layer == 0 ? colors.outer() : colors.inner(), Reforge.SINGULARITIES.get(material).get()));

        ModelLoadingRegistry.INSTANCE.registerModelProvider((resources, models) -> CosmicRenderer.models().forEach(models));
        // Drawn directly, so no model asks for these.
        ClientSpriteRegistryCallback.event(InventoryMenu.BLOCK_ATLAS).register((atlas, sprites) -> CosmicRenderer.HALOS.forEach((item, halo) -> {
            sprites.register(CosmicRenderer.model(halo.texture()));
            if (halo.pulses()) {
                sprites.register(CosmicRenderer.model(item));
            }
        }));
        for (Item item : CosmicRenderer.items()) {
            BuiltinItemRendererRegistry.INSTANCE.register(item, CosmicRenderer::render);
        }
        ArmorRenderer.register(InfinityArmorModel::render, Reforge.INFINITY_HELMET.get(), Reforge.INFINITY_BREASTPLATE.get(),
                Reforge.INFINITY_LEGGINGS.get(), Reforge.INFINITY_BOOTS.get());
        ItemTooltipCallback.EVENT.register(Tooltips::add);
    }

    /** The game only looks for shaders in its own folder in this version, so that is where the files are. */
    public static Pair<ShaderInstance, Consumer<ShaderInstance>> loadShader(ResourceManager resources) {
        try {
            return Pair.of(new ShaderInstance(resources, "avaritia_cosmic", DefaultVertexFormat.BLOCK), shader -> CosmicRenderer.shader = shader);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not load the starfield shader", exception);
        }
    }

    private static class HeavenArrowRenderer extends ArrowRenderer<HeavenArrow> {
        private static final ResourceLocation TEXTURE = new ResourceLocation(Reforge.MOD_ID, "textures/entity/heaven_arrow.png");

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
