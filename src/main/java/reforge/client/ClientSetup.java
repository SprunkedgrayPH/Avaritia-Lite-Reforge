package reforge.client;

import java.util.Arrays;
import java.util.Map;

import com.google.common.collect.ImmutableMap;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.model.ModelLoadingRegistry;
import net.fabricmc.fabric.api.client.render.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.render.EntityRendererRegistry;
import net.fabricmc.fabric.api.event.client.ClientSpriteRegistryCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import reforge.AreaMode;
import reforge.EndestPearl;
import reforge.GapingVoid;
import reforge.HeavenArrow;
import reforge.PetBlackHole;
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
            .build();

    @Override
    public void onInitializeClient() {
        MenuScreens.register(Reforge.EXTREME_TABLE_MENU.get(), ExtremeTableScreen::new);
        MenuScreens.register(Reforge.NEUTRON_COLLECTOR_MENU.get(), MachineScreen::new);
        MenuScreens.register(Reforge.COMPRESSOR_MENU.get(), MachineScreen::new);

        EntityRendererRegistry.INSTANCE.register(HeavenArrow.class, (manager, context) -> new HeavenArrowRenderer(manager));
        EntityRendererRegistry.INSTANCE.register(EndestPearl.class, (manager, context) -> new ThrownItemRenderer<>(manager, context.getItemRenderer()));
        EntityRendererRegistry.INSTANCE.register(GapingVoid.class, (manager, context) -> new BlackHoleRenderer(manager));
        EntityRendererRegistry.INSTANCE.register(PetBlackHole.class, (manager, context) -> new BlackHoleRenderer(manager));

        for (Registered<Item> tool : Arrays.asList(Reforge.INFINITY_PICKAXE, Reforge.INFINITY_SHOVEL)) {
            tool.get().addProperty(new ResourceLocation(Reforge.MOD_ID, "area_mode"),
                    (stack, level, entity) -> AreaMode.isOn(stack) ? 1.0F : 0.0F);
        }
        SINGULARITY_COLORS.forEach((material, colors) ->
                ColorProviderRegistry.ITEM.register((stack, layer) -> layer == 0 ? colors.outer : colors.inner, Reforge.SINGULARITIES.get(material).get()));

        ModelLoadingRegistry.INSTANCE.registerAppender((resources, models) -> CosmicRenderer.models().forEach(models));
        // Drawn directly, so no model asks for these.
        ClientSpriteRegistryCallback.event(TextureAtlas.LOCATION_BLOCKS).register((atlas, sprites) -> CosmicRenderer.HALOS.forEach((item, halo) -> {
            sprites.register(CosmicRenderer.model(halo.texture));
            if (halo.pulses) {
                sprites.register(CosmicRenderer.model(item));
            }
        }));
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
        public void render(HeavenArrow arrow, double x, double y, double z, float yaw, float partialTick) {
            Minecraft.getInstance().gameRenderer.turnOffLightLayer();
            super.render(arrow, x, y, z, yaw, partialTick);
            Minecraft.getInstance().gameRenderer.turnOnLightLayer();
        }
    }
}
