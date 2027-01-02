package reforge.client;

import com.mojang.blaze3d.platform.GlStateManager;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import reforge.MachineMenu;
import reforge.Reforge;

public class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private static final ResourceLocation COMPRESSOR = new ResourceLocation(Reforge.MOD_ID, "textures/gui/neutronium_compressor.png");
    private static final ResourceLocation COLLECTOR = new ResourceLocation(Reforge.MOD_ID, "textures/gui/neutron_collector.png");
    private static final int TEXT_COLOR = 0x404040;
    private static final int ARROW_WIDTH = 24;

    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    public void render(int mouseX, int mouseY, float partialTick) {
        renderBackground();
        super.render(mouseX, mouseY, partialTick);
        renderTooltip(mouseX, mouseY);
    }

    @Override
    protected void renderBg(float partialTick, int mouseX, int mouseY) {
        ResourceLocation background = menu.hasInput() ? COMPRESSOR : COLLECTOR;
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        minecraft.getTextureManager().bind(background);
        blit(leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (menu.hasInput() && menu.needed() > 0) {
            blit(leftPos + 79, topPos + 26, 176, 14, menu.done() * ARROW_WIDTH / menu.needed() + 1, 16);
        }
    }

    @Override
    protected void renderLabels(int mouseX, int mouseY) {
        String name = title.getColoredString();
        font.draw(name, (imageWidth - font.width(name)) / 2.0F, 6.0F, TEXT_COLOR);
        font.draw(inventory.getDisplayName().getColoredString(), 8.0F, imageHeight - 94.0F, TEXT_COLOR);
        if (menu.needed() == 0) {
            return;
        }
        if (menu.hasInput()) {
            font.draw(menu.done() + " / " + menu.needed(), 41, 49, TEXT_COLOR);
            font.draw(menu.material().getDescription().getColoredString(), 41, 60, TEXT_COLOR);
        } else {
            String percent = menu.done() * 100 / menu.needed() + "%";
            font.draw(percent, (imageWidth - font.width(percent)) / 2, 60, TEXT_COLOR);
        }
    }
}
