package reforge.client;

import reforge.MatterClusterItem;
import reforge.InfinitySwordItem;
import reforge.InfinityBowItem;
import reforge.InfinityArmorItem;
import reforge.CosmicItem;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import java.util.function.Supplier;
import java.io.IOException;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;

import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import reforge.AreaMode;
import reforge.HeavenArrow;
import reforge.Reforge;

@EventBusSubscriber(modid = Reforge.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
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

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (Supplier<Item> tool : List.of(Reforge.INFINITY_PICKAXE, Reforge.INFINITY_SHOVEL)) {
                ItemProperties.register(tool.get(), ResourceLocation.fromNamespaceAndPath(Reforge.MOD_ID, "area_mode"),
                        (stack, level, entity, seed) -> AreaMode.isOn(stack) ? 1.0F : 0.0F);
            }
        });
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(Reforge.EXTREME_TABLE_MENU.get(), ExtremeTableScreen::new);
        event.register(Reforge.NEUTRON_COLLECTOR_MENU.get(), MachineScreen::new);
        event.register(Reforge.COMPRESSOR_MENU.get(), MachineScreen::new);
    }

    @SubscribeEvent
    public static void registerItemDrawing(RegisterClientExtensionsEvent event) {
        for (Supplier<? extends Item> entry : Reforge.ITEMS.getEntries()) {
            Item item = entry.get();
            if (item instanceof InfinityArmorItem) {
                event.registerItem(InfinityArmorModel.EXTENSIONS, item);
            } else if (item instanceof CosmicItem || item instanceof InfinityBowItem || item instanceof InfinitySwordItem || item instanceof MatterClusterItem) {
                event.registerItem(CosmicRenderer.EXTENSIONS, item);
            }
        }
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Reforge.HEAVEN_ARROW.get(), HeavenArrowRenderer::new);
        event.registerEntityRenderer(Reforge.ENDEST_PEARL_ENTITY.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(Reforge.GAPING_VOID.get(), BlackHoleRenderer::new);
        event.registerEntityRenderer(Reforge.PET_BLACK_HOLE_ENTITY.get(), BlackHoleRenderer::new);
    }

    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        for (String name : CosmicRenderer.PLAIN_MODELS) {
            event.register(CosmicRenderer.model(name + "_base"));
        }
        for (String name : CosmicRenderer.COSMIC_MODELS) {
            event.register(CosmicRenderer.model(name + "_base"));
            event.register(CosmicRenderer.model(name + "_mask"));
        }
    }

    @SubscribeEvent
    public static void registerColors(RegisterColorHandlersEvent.Item event) {
        SINGULARITY_COLORS.forEach((material, colors) ->
                event.register((stack, layer) -> 0xFF000000 | (layer == 0 ? colors.outer() : colors.inner()), Reforge.SINGULARITIES.get(material).get()));
    }

    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(Reforge.MOD_ID, "cosmic"), DefaultVertexFormat.BLOCK),
                shader -> CosmicRenderer.shader = shader);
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
