package reforge.client;

import com.mojang.blaze3d.platform.GLX;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import com.google.common.collect.ImmutableMap;
import java.util.Arrays;
import net.minecraftforge.client.event.TextureStitchEvent;
import java.util.Map;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DeferredWorkQueue;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.RegistryObject;
import reforge.AreaMode;
import reforge.EndestPearl;
import reforge.GapingVoid;
import reforge.HeavenArrow;
import reforge.PetBlackHole;
import reforge.Reforge;

@Mod.EventBusSubscriber(modid = Reforge.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    private static class SingularityColors {
        final int inner;
        final int outer;

        SingularityColors(int inner, int outer) {
            this.inner = inner;
            this.outer = outer;
        }
    }

    private static final Map<String, SingularityColors> SINGULARITY_COLORS = ImmutableMap.<String, SingularityColors>builder()
            .put("iron", new SingularityColors(0xBFBFBF, 0x7F7F7F))
            .put("golden", new SingularityColors(0xE8EF23, 0xDBA213))
            .put("lapis", new SingularityColors(0x5A82E2, 0x224BAF))
            .put("redstone", new SingularityColors(0xDF0000, 0x900000))
            .put("nether_quartz", new SingularityColors(0xEEEBE6, 0x94867D))
            .put("diamond", new SingularityColors(0x8FF5EC, 0x2A9D96))
            .put("emerald", new SingularityColors(0x3FE07A, 0x0F7A3A))
            .build();

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        RenderingRegistry.registerEntityRenderingHandler(HeavenArrow.class, HeavenArrowRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(EndestPearl.class,
                manager -> new ThrownItemRenderer<>(manager, Minecraft.getInstance().getItemRenderer()));
        RenderingRegistry.registerEntityRenderingHandler(GapingVoid.class, BlackHoleRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(PetBlackHole.class, BlackHoleRenderer::new);
        DeferredWorkQueue.runLater(() -> {
            MenuScreens.register(Reforge.EXTREME_TABLE_MENU.get(), ExtremeTableScreen::new);
            MenuScreens.register(Reforge.NEUTRON_COLLECTOR_MENU.get(), MachineScreen::new);
            MenuScreens.register(Reforge.COMPRESSOR_MENU.get(), MachineScreen::new);
            for (RegistryObject<Item> tool : Arrays.asList(Reforge.INFINITY_PICKAXE, Reforge.INFINITY_SHOVEL)) {
                tool.get().addProperty(new ResourceLocation(Reforge.MOD_ID, "area_mode"),
                        (stack, level, entity) -> AreaMode.isOn(stack) ? 1.0F : 0.0F);
            }
        });
    }

    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        for (String name : CosmicRenderer.PLAIN_MODELS) {
            ModelLoader.addSpecialModel(CosmicRenderer.model(name + "_base"));
        }
        for (String name : CosmicRenderer.COSMIC_MODELS) {
            ModelLoader.addSpecialModel(CosmicRenderer.model(name + "_base"));
            ModelLoader.addSpecialModel(CosmicRenderer.model(name + "_mask"));
        }
    }

    /** This version doesn't tell the renderer where the item is, so its model has to pass that on. */
    @SubscribeEvent
    public static void onModelsBaked(ModelBakeEvent event) {
        event.getModelRegistry().replaceAll((name, model) -> name.getNamespace().equals(Reforge.MOD_ID) && model != null && model.isCustomRenderer()
                ? new ContextModel(model) : model);
    }

    /** Drawn directly, so no model asks for these. */
    @SubscribeEvent
    public static void registerSprites(TextureStitchEvent.Pre event) {
        if (event.getMap() == Minecraft.getInstance().getTextureAtlas()) {
            CosmicRenderer.HALOS.forEach((item, halo) -> {
                event.addSprite(CosmicRenderer.model(halo.texture));
                if (halo.pulses) {
                    event.addSprite(CosmicRenderer.model(item));
                }
            });
        }
    }

    @SubscribeEvent
    public static void registerColors(ColorHandlerEvent.Item event) {
        SINGULARITY_COLORS.forEach((material, colors) ->
                event.getItemColors().register((stack, layer) -> layer == 0 ? colors.outer : colors.inner, Reforge.SINGULARITIES.get(material).get()));
    }

    private static class HeavenArrowRenderer extends ArrowRenderer<HeavenArrow> {
        private static final ResourceLocation TEXTURE = new ResourceLocation(Reforge.MOD_ID, "textures/entity/heaven_arrow.png");

        HeavenArrowRenderer(EntityRenderDispatcher manager) {
            super(manager);
        }

        @Override
        public ResourceLocation getTextureLocation(HeavenArrow arrow) {
            return TEXTURE;
        }

        /** It glows in the dark. */
        @Override
        public void render(HeavenArrow arrow, double x, double y, double z, float yaw, float partialTick) {
            GLX.glMultiTexCoord2f(GLX.GL_TEXTURE1, 240.0F, 240.0F);
            super.render(arrow, x, y, z, yaw, partialTick);
        }
    }
}
