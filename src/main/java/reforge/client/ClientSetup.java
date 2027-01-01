package reforge.client;

import net.minecraft.world.inventory.InventoryMenu;
import net.minecraftforge.client.event.TextureStitchEvent;
import java.io.IOException;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ForgeModelBakery;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.RegistryObject;
import reforge.AreaMode;
import reforge.HeavenArrow;
import reforge.Reforge;

@Mod.EventBusSubscriber(modid = Reforge.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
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
            MenuScreens.register(Reforge.EXTREME_TABLE_MENU.get(), ExtremeTableScreen::new);
            MenuScreens.register(Reforge.NEUTRON_COLLECTOR_MENU.get(), MachineScreen::new);
            MenuScreens.register(Reforge.COMPRESSOR_MENU.get(), MachineScreen::new);
            for (RegistryObject<Item> tool : List.of(Reforge.INFINITY_PICKAXE, Reforge.INFINITY_SHOVEL)) {
                ItemProperties.register(tool.get(), new ResourceLocation(Reforge.MOD_ID, "area_mode"),
                        (stack, level, entity, seed) -> AreaMode.isOn(stack) ? 1.0F : 0.0F);
            }
        });
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Reforge.HEAVEN_ARROW.get(), HeavenArrowRenderer::new);
        event.registerEntityRenderer(Reforge.ENDEST_PEARL_ENTITY.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(Reforge.GAPING_VOID.get(), BlackHoleRenderer::new);
        event.registerEntityRenderer(Reforge.PET_BLACK_HOLE_ENTITY.get(), BlackHoleRenderer::new);
    }

    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        for (String name : CosmicRenderer.PLAIN_MODELS) {
            ForgeModelBakery.addSpecialModel(CosmicRenderer.model(name + "_base"));
        }
        for (String name : CosmicRenderer.COSMIC_MODELS) {
            ForgeModelBakery.addSpecialModel(CosmicRenderer.model(name + "_base"));
            ForgeModelBakery.addSpecialModel(CosmicRenderer.model(name + "_mask"));
        }
    }

    /** Drawn directly, so no model asks for these. */
    @SubscribeEvent
    public static void registerSprites(TextureStitchEvent.Pre event) {
        if (event.getAtlas().location().equals(InventoryMenu.BLOCK_ATLAS)) {
            CosmicRenderer.HALOS.forEach((item, halo) -> {
                event.addSprite(CosmicRenderer.model(halo.texture()));
                if (halo.pulses()) {
                    event.addSprite(CosmicRenderer.model(item));
                }
            });
        }
    }

    @SubscribeEvent
    public static void registerColors(ColorHandlerEvent.Item event) {
        SINGULARITY_COLORS.forEach((material, colors) ->
                event.getItemColors().register((stack, layer) -> layer == 0 ? colors.outer() : colors.inner(), Reforge.SINGULARITIES.get(material).get()));
    }

    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceManager(), new ResourceLocation(Reforge.MOD_ID, "cosmic"), DefaultVertexFormat.BLOCK),
                shader -> CosmicRenderer.shader = shader);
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
