package reforge.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import reforge.ExtremeTableMenu;

public class ExtremeTableScreen extends AbstractContainerScreen<ExtremeTableMenu> {
    private static final int BORDER = 0xFF5FD8E8;
    private static final int BACKGROUND = 0xFF1B1526;
    private static final int SLOT_EDGE = 0xFF4A3A66;
    private static final int SLOT_FILL = 0xFF2C2240;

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
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, BORDER);
        graphics.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, BACKGROUND);
        for (Slot slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, slot.index == 0 ? BORDER : SLOT_EDGE);
            graphics.fill(x, y, x + 16, y + 16, SLOT_FILL);
        }
        graphics.drawString(font, "\u2192", leftPos + 187, topPos + ExtremeTableMenu.RESULT_Y + 4, BORDER, false);
    }

    /** The grid fills the window, so there is no room for the usual titles. */
    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    }
}
