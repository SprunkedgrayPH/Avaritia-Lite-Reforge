package reforge.client;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import reforge.ExtremeTableMenu;
import reforge.Reforge;

public class ExtremeTableScreen extends AbstractContainerScreen<ExtremeTableMenu> {
    private static final Identifier BACKGROUND = Identifier.fromNamespaceAndPath(Reforge.MOD_ID, "textures/gui/extreme_crafting_table.png");

    public ExtremeTableScreen(ExtremeTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 238, 256);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
    }

    /** The grid fills the window, so there is no room for the usual titles. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    }
}
