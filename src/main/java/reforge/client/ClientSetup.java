package reforge.client;

import java.util.Locale;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.CoreShaders;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import reforge.CompressorRecipe;
import reforge.HeavenArrow;
import reforge.Reforge;

public class ClientSetup implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MenuScreens.register(Reforge.EXTREME_TABLE_MENU.get(), ExtremeTableScreen::new);
        MenuScreens.register(Reforge.NEUTRON_COLLECTOR_MENU.get(), MachineScreen::new);
        MenuScreens.register(Reforge.COMPRESSOR_MENU.get(), MachineScreen::new);

        EntityRendererRegistry.register(Reforge.HEAVEN_ARROW.get(), HeavenArrowRenderer::new);
        EntityRendererRegistry.register(Reforge.ENDEST_PEARL_ENTITY.get(), ThrownItemRenderer::new);
        EntityRendererRegistry.register(Reforge.GAPING_VOID.get(), BlackHoleRenderer::new);
        EntityRendererRegistry.register(Reforge.PET_BLACK_HOLE_ENTITY.get(), BlackHoleRenderer::new);

        CoreShaders.getProgramsToPreload().add(Cosmic.SHADER);
        ItemModels.ID_MAPPER.put(id("cosmic"), CosmicItemModel.Unbaked.CODEC);
        for (ItemLook look : ItemLook.values()) {
            ConditionalItemModelProperties.ID_MAPPER.put(id(look.name().toLowerCase(Locale.ROOT)), look.type());
        }
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, layers, context) -> addArmor(renderer, layers));
        ClientPlayNetworking.registerGlobalReceiver(CompressorRecipe.Sync.TYPE, (sync, context) -> CompressorRecipe.onClient = sync.recipes());
        ItemTooltipCallback.EVENT.register(Tooltips::add);
    }

    /** For players, and every other creature that is shaped like one. The checks make sure that the types fit, which Java can't see here. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void addArmor(LivingEntityRenderer renderer, LivingEntityFeatureRendererRegistrationCallback.RegistrationHelper layers) {
        if (renderer.getModel() instanceof HumanoidModel && renderer.createRenderState() instanceof HumanoidRenderState) {
            layers.register(new InfinityArmorLayer(renderer));
        }
    }

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(Reforge.MOD_ID, name);
    }

    private static class HeavenArrowRenderer extends ArrowRenderer<HeavenArrow, ArrowRenderState> {
        private static final ResourceLocation TEXTURE = id("textures/entity/heaven_arrow.png");

        HeavenArrowRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        protected ResourceLocation getTextureLocation(ArrowRenderState arrow) {
            return TEXTURE;
        }

        @Override
        public ArrowRenderState createRenderState() {
            return new ArrowRenderState();
        }

        /** It glows in the dark. */
        @Override
        protected int getBlockLightLevel(HeavenArrow arrow, BlockPos pos) {
            return 15;
        }
    }
}
