package reforge.client;

import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.api.distmarker.Dist;
import net.minecraft.world.item.crafting.RecipeHolder;
import reforge.CompressorRecipe;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import reforge.MachineMenu;
import reforge.Reforge;

@EventBusSubscriber(modid = Reforge.MOD_ID, value = Dist.CLIENT)
public class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private static final ResourceLocation COMPRESSOR = ResourceLocation.fromNamespaceAndPath(Reforge.MOD_ID, "textures/gui/neutronium_compressor.png");
    private static final ResourceLocation COLLECTOR = ResourceLocation.fromNamespaceAndPath(Reforge.MOD_ID, "textures/gui/neutron_collector.png");
    private static final int TEXT_COLOR = 0x404040;
    private static final int ARROW_WIDTH = 24;

    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @SubscribeEvent
    public static void onRecipes(RecipesReceivedEvent event) {
        CompressorRecipe.onClient = event.getRecipeMap().byType(Reforge.COMPRESSING.get()).stream().map(RecipeHolder::value).toList();
    }

    @Override
    protected void init() {
        super.init();
        titleLabelX = (imageWidth - font.width(title)) / 2;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        ResourceLocation background = menu.hasInput() ? COMPRESSOR : COLLECTOR;
        graphics.blit(RenderType::guiTextured, background, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        if (menu.hasInput() && menu.needed() > 0) {
            graphics.blit(RenderType::guiTextured, background, leftPos + 79, topPos + 26, 176.0F, 14.0F, menu.done() * ARROW_WIDTH / menu.needed() + 1, 16, 256, 256);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        if (menu.needed() == 0) {
            return;
        }
        if (menu.hasInput()) {
            graphics.drawString(font, menu.done() + " / " + menu.needed(), 41, 49, TEXT_COLOR, false);
            graphics.drawString(font, menu.material().getName(), 41, 60, TEXT_COLOR, false);
        } else {
            String percent = menu.done() * 100 / menu.needed() + "%";
            graphics.drawString(font, percent, (imageWidth - font.width(percent)) / 2, 60, TEXT_COLOR, false);
        }
    }
}
