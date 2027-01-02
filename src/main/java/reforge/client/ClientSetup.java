package reforge.client;

import java.util.Arrays;
import java.util.Map;

import com.google.common.collect.ImmutableMap;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.model.ModelLoadingRegistry;
import net.fabricmc.fabric.api.client.rendereregistry.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderingRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.event.client.ClientSpriteRegistryCallback;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import reforge.AreaMode;
import reforge.HeavenArrow;
import reforge.Reforge;
import reforge.Registered;

public class ClientSetup implements ClientModInitializer {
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
            .put("netherite", new SingularityColors(0x6B5F63, 0x2F282B))
            .build();

    @Override
    public void onInitializeClient() {
        MenuScreens.register(Reforge.EXTREME_TABLE_MENU.get(), ExtremeTableScreen::new);
        MenuScreens.register(Reforge.NEUTRON_COLLECTOR_MENU.get(), MachineScreen::new);
        MenuScreens.register(Reforge.COMPRESSOR_MENU.get(), MachineScreen::new);

        EntityRendererRegistry.INSTANCE.register(Reforge.HEAVEN_ARROW.get(), (manager, context) -> new HeavenArrowRenderer(manager));
        EntityRendererRegistry.INSTANCE.register(Reforge.ENDEST_PEARL_ENTITY.get(), (manager, context) -> new ThrownItemRenderer<>(manager, context.getItemRenderer()));
        EntityRendererRegistry.INSTANCE.register(Reforge.GAPING_VOID.get(), (manager, context) -> new BlackHoleRenderer(manager));
        EntityRendererRegistry.INSTANCE.register(Reforge.PET_BLACK_HOLE_ENTITY.get(), (manager, context) -> new BlackHoleRenderer(manager));

        for (Registered<Item> tool : Arrays.asList(Reforge.INFINITY_PICKAXE, Reforge.INFINITY_SHOVEL)) {
            ItemProperties.register(tool.get(), new ResourceLocation(Reforge.MOD_ID, "area_mode"),
                    (stack, level, entity) -> AreaMode.isOn(stack) ? 1.0F : 0.0F);
        }
        SINGULARITY_COLORS.forEach((material, colors) ->
                ColorProviderRegistry.ITEM.register((stack, layer) -> layer == 0 ? colors.outer : colors.inner, Reforge.SINGULARITIES.get(material).get()));

        ModelLoadingRegistry.INSTANCE.registerModelProvider((resources, models) -> CosmicRenderer.models().forEach(models));
        // Drawn directly, so no model asks for these.
        ClientSpriteRegistryCallback.event(InventoryMenu.BLOCK_ATLAS).register((atlas, sprites) -> CosmicRenderer.HALOS.forEach((item, halo) -> {
            sprites.register(CosmicRenderer.model(halo.texture));
            if (halo.pulses) {
                sprites.register(CosmicRenderer.model(item));
            }
        }));
        for (Item item : CosmicRenderer.items()) {
            BuiltinItemRendererRegistry.INSTANCE.register(item, CosmicRenderer::render);
        }
        ArmorRenderingRegistry.registerModel((wearer, stack, slot, model) -> InfinityArmorModel.of(wearer, slot), Reforge.INFINITY_HELMET.get(), Reforge.INFINITY_BREASTPLATE.get(),
                Reforge.INFINITY_LEGGINGS.get(), Reforge.INFINITY_BOOTS.get());
        ArmorRenderingRegistry.registerTexture((wearer, stack, slot, inner, suffix, texture) -> InfinityArmorModel.TEXTURE, Reforge.INFINITY_HELMET.get(), Reforge.INFINITY_BREASTPLATE.get(),
                Reforge.INFINITY_LEGGINGS.get(), Reforge.INFINITY_BOOTS.get());
        ItemTooltipCallback.EVENT.register(Tooltips::add);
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
        protected int getBlockLightLevel(HeavenArrow arrow, BlockPos pos) {
            return 15;
        }
    }
}
