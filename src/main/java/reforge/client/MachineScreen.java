package reforge.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import reforge.MachineMenu;

public class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private static final int BAR_WIDTH = 40;

    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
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
        int barX = leftPos + (imageWidth - BAR_WIDTH) / 2;
        int barY = topPos + (menu.hasInput() ? MachineMenu.SLOT_Y + 6 : MachineMenu.SLOT_Y + 22);
        graphics.fill(barX, barY, barX + BAR_WIDTH, barY + 4, Panel.SLOT_EDGE);
        if (menu.needed() > 0) {
            graphics.fill(barX, barY, barX + BAR_WIDTH * menu.done() / menu.needed(), barY + 4, Panel.BORDER);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, Panel.BORDER, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, Panel.BORDER, false);
        if (menu.hasInput() && menu.needed() > 0) {
            graphics.drawCenteredString(font, menu.done() + " / " + menu.needed(), imageWidth / 2, MachineMenu.SLOT_Y + 22, Panel.BORDER);
        }
    }
}
