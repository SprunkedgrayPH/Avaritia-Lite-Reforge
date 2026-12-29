package reforge.client;

import java.io.IOException;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SpectralArrowRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import reforge.HeavenArrow;
import reforge.Reforge;

@Mod.EventBusSubscriber(modid = Reforge.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(Reforge.EXTREME_TABLE_MENU.get(), ExtremeTableScreen::new);
            MenuScreens.register(Reforge.NEUTRON_COLLECTOR_MENU.get(), MachineScreen::new);
            MenuScreens.register(Reforge.COMPRESSOR_MENU.get(), MachineScreen::new);
        });
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Reforge.HEAVEN_ARROW.get(), HeavenArrowRenderer::new);
    }

    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        event.register(CosmicRenderer.HALO_MODEL);
        for (String name : CosmicRenderer.COSMIC_ITEMS) {
            event.register(CosmicRenderer.model(name + "_base"));
            event.register(CosmicRenderer.model(name + "_mask"));
        }
        for (String material : Reforge.SINGULARITIES.keySet()) {
            event.register(CosmicRenderer.model(material + "_singularity_base"));
        }
    }

    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), new ResourceLocation(Reforge.MOD_ID, "cosmic"), DefaultVertexFormat.BLOCK),
                shader -> CosmicRenderer.shader = shader);
    }

    private static class HeavenArrowRenderer extends ArrowRenderer<HeavenArrow> {
        HeavenArrowRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(HeavenArrow arrow) {
            return SpectralArrowRenderer.SPECTRAL_ARROW_LOCATION;
        }
    }
}
