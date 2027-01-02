package reforge.client;

import com.mojang.blaze3d.platform.GlStateManager;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import reforge.ExtremeTableMenu;
import reforge.Reforge;

public class ExtremeTableScreen extends AbstractContainerScreen<ExtremeTableMenu> {
    private static final ResourceLocation BACKGROUND = new ResourceLocation(Reforge.MOD_ID, "textures/gui/extreme_crafting_table.png");

    public ExtremeTableScreen(ExtremeTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 238;
        imageHeight = 256;
    }

    @Override
    public void render(int mouseX, int mouseY, float partialTick) {
        renderBackground();
        super.render(mouseX, mouseY, partialTick);
        renderTooltip(mouseX, mouseY);
    }

    @Override
    protected void renderBg(float partialTick, int mouseX, int mouseY) {
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        minecraft.getTextureManager().bind(BACKGROUND);
        blit(leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    /** The grid fills the window, so there is no room for the usual titles. */
    @Override
    protected void renderLabels(int mouseX, int mouseY) {
    }
}
