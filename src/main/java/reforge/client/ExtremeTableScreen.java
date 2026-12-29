package reforge.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import reforge.ExtremeTableMenu;

public class ExtremeTableScreen extends AbstractContainerScreen<ExtremeTableMenu> {
    public ExtremeTableScreen(ExtremeTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 240;
        imageHeight = ExtremeTableMenu.HEIGHT;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        Panel.draw(graphics, leftPos, topPos, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            Panel.drawSlot(graphics, leftPos + slot.x, topPos + slot.y, slot.index == 0);
        }
        graphics.drawString(font, "\u2192", leftPos + 187, topPos + ExtremeTableMenu.RESULT_Y + 4, Panel.BORDER, false);
    }

    /** The grid fills the window, so there is no room for the usual titles. */
    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    }
}
