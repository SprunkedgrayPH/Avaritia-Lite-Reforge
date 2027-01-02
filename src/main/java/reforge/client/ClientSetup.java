package reforge.client;

import java.util.Locale;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import reforge.CompressorRecipe;
import reforge.ExtremeTableMenu;
import reforge.HeavenArrow;
import reforge.MachineMenu;
import reforge.Reforge;

public class ClientSetup implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // The game finds a screen by looking for the same name as the menu has.
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, id("extreme_crafting_table"), (MenuScreens.ScreenConstructor<ExtremeTableMenu, ExtremeTableScreen>) ExtremeTableScreen::new);
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, id("neutron_collector"), (MenuScreens.ScreenConstructor<MachineMenu, MachineScreen>) MachineScreen::new);
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, id("neutronium_compressor"), (MenuScreens.ScreenConstructor<MachineMenu, MachineScreen>) MachineScreen::new);

        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, Reforge.HEAVEN_ARROW.get(), HeavenArrowRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, Reforge.ENDEST_PEARL_ENTITY.get(), ThrownItemRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, Reforge.GAPING_VOID.get(), BlackHoleRenderer::new);
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, Reforge.PET_BLACK_HOLE_ENTITY.get(), BlackHoleRenderer::new);

        Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE, id("cosmic"), CosmicItemModel.Unbaked.CODEC);
        for (ItemLook look : ItemLook.values()) {
            Registry.register(BuiltInClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE, id(look.name().toLowerCase(Locale.ROOT)), look.type());
        }
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, layers, context) -> addArmor(renderer, layers));
        ClientPlayNetworking.registerGlobalReceiver(CompressorRecipe.Sync.TYPE, (sync, context) -> CompressorRecipe.onClient = sync.recipes());
        ItemTooltipCallback.EVENT.register(Tooltips::add);
    }

    /** For players, and every other creature that is shaped like one. The checks make sure that the types fit, which Java can't see here. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void addArmor(LivingEntityRenderer renderer, LivingEntityRenderLayerRegistrationCallback.RegistrationHelper layers) {
        if (renderer.getModel() instanceof HumanoidModel && renderer.createRenderState() instanceof HumanoidRenderState) {
            layers.register(new InfinityArmorLayer(renderer));
        }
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
