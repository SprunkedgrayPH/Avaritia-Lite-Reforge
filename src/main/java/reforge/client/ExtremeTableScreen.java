package reforge.client;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.entity.player.PlayerInventory;
import reforge.ExtremeTableMenu;
import reforge.Reforge;

public class ExtremeTableScreen extends ContainerScreen<ExtremeTableMenu> {
    private static final ResourceLocation BACKGROUND = new ResourceLocation(Reforge.MOD_ID, "textures/gui/extreme_crafting_table.png");

    public ExtremeTableScreen(ExtremeTableMenu menu, PlayerInventory inventory, ITextComponent title) {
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
