package reforge.client;

import java.util.Locale;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterConditionalItemModelPropertyEvent;
import net.neoforged.neoforge.client.event.RegisterItemModelsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import reforge.HeavenArrow;
import reforge.Reforge;

@EventBusSubscriber(modid = Reforge.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(Reforge.EXTREME_TABLE_MENU.get(), ExtremeTableScreen::new);
        event.register(Reforge.NEUTRON_COLLECTOR_MENU.get(), MachineScreen::new);
        event.register(Reforge.COMPRESSOR_MENU.get(), MachineScreen::new);
    }

    @SubscribeEvent
    public static void registerItemModels(RegisterItemModelsEvent event) {
        event.register(id("cosmic"), CosmicItemModel.Unbaked.CODEC);
    }

    @SubscribeEvent
    public static void registerItemLooks(RegisterConditionalItemModelPropertyEvent event) {
        for (ItemLook look : ItemLook.values()) {
            event.register(id(look.name().toLowerCase(Locale.ROOT)), look.type());
        }
    }

    /** Players, and every other creature that is shaped like one. */
    @SubscribeEvent
    public static void addArmor(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            addArmor(event.getSkin(skin));
        }
        for (EntityType<?> type : event.getEntityTypes()) {
            addArmor(event.getRenderer(type));
        }
    }

    /** The checks make sure that the types fit, which Java can't see here. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void addArmor(EntityRenderer<?, ?> renderer) {
        if (renderer instanceof LivingEntityRenderer living && living.getModel() instanceof HumanoidModel
                && living.createRenderState() instanceof HumanoidRenderState) {
            living.addLayer(new InfinityArmorLayer(living));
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
    public static void registerShaders(RegisterShadersEvent event) {
        event.registerShader(Cosmic.SHADER);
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
