package reforge.client;

import net.minecraft.client.gui.GuiGraphics;

/** The dark window that all our screens are drawn on. */
final class Panel {
    static final int BORDER = 0xFF5FD8E8;
    static final int SLOT_EDGE = 0xFF4A3A66;
    private static final int BACKGROUND = 0xFF1B1526;
    private static final int SLOT_FILL = 0xFF2C2240;

    static void draw(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, BORDER);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, BACKGROUND);
    }

    static void drawSlot(GuiGraphics graphics, int x, int y, boolean highlighted) {
        graphics.fill(x - 1, y - 1, x + 17, y + 17, highlighted ? BORDER : SLOT_EDGE);
        graphics.fill(x, y, x + 16, y + 16, SLOT_FILL);
    }
}
