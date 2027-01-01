package reforge.client;

import reforge.PetBlackHole;
import reforge.GapingVoid;
import reforge.EndestPearl;
import reforge.MachineMenu;
import reforge.ExtremeTableMenu;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.core.registries.ClientRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.Locale;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import reforge.HeavenArrow;
import reforge.Reforge;

@EventBusSubscriber(modid = Reforge.MOD_ID, value = Dist.CLIENT)
public class ClientSetup {
    /** The game finds a screen or an entity's renderer by looking for the same name as the menu or the entity has. */
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.<MenuScreens.ScreenConstructor<?, ?>>register(ClientRegistries.MENU_SCREEN, entries -> {
            entries.register(id("extreme_crafting_table"), (MenuScreens.ScreenConstructor<ExtremeTableMenu, ExtremeTableScreen>) ExtremeTableScreen::new);
            entries.register(id("neutron_collector"), (MenuScreens.ScreenConstructor<MachineMenu, MachineScreen>) MachineScreen::new);
            entries.register(id("neutronium_compressor"), (MenuScreens.ScreenConstructor<MachineMenu, MachineScreen>) MachineScreen::new);
        });
        event.<EntityRendererProvider<?>>register(ClientRegistries.ENTITY_RENDERER, entries -> {
            entries.register(id("heaven_arrow"), (EntityRendererProvider<HeavenArrow>) HeavenArrowRenderer::new);
            entries.register(id("endest_pearl"), (EntityRendererProvider<EndestPearl>) ThrownItemRenderer::new);
            entries.register(id("gaping_void"), (EntityRendererProvider<GapingVoid>) BlackHoleRenderer::new);
            entries.register(id("pet_black_hole"), (EntityRendererProvider<PetBlackHole>) BlackHoleRenderer::new);
        });
        event.register(ClientRegistries.ITEM_MODEL_TYPE, entries -> entries.register(id("cosmic"), CosmicItemModel.Unbaked.CODEC));
        event.register(ClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE, entries -> {
            for (ItemLook look : ItemLook.values()) {
                entries.register(id(look.name().toLowerCase(Locale.ROOT)), look.type());
            }
        });
    }

    /** Players, and every other creature that is shaped like one. */
    @SubscribeEvent
    public static void addArmor(EntityRenderersEvent.AddLayers event) {
        for (PlayerModelType skin : event.getSkins()) {
            addArmor(event.getPlayerRenderer(skin));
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
    public static void registerPipelines(RegisterRenderPipelinesEvent event) {
        CosmicRenderType.register(event);
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(Reforge.MOD_ID, name);
    }

    private static class HeavenArrowRenderer extends ArrowRenderer<HeavenArrow, ArrowRenderState> {
        private static final Identifier TEXTURE = id("textures/entity/heaven_arrow.png");

        HeavenArrowRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        protected Identifier getTextureLocation(ArrowRenderState arrow) {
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
