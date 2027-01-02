package reforge.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;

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
    protected void init() {
        super.init();
        titleLabelX = (imageWidth - font.width(title)) / 2;
    }

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float partialTick) {
        renderBackground(pose);
        super.render(pose, mouseX, mouseY, partialTick);
        renderTooltip(pose, mouseX, mouseY);
    }

    @Override
    protected void renderBg(PoseStack pose, float partialTick, int mouseX, int mouseY) {
        ResourceLocation background = menu.hasInput() ? COMPRESSOR : COLLECTOR;
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        minecraft.getTextureManager().bind(background);
        blit(pose, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (menu.hasInput() && menu.needed() > 0) {
            blit(pose, leftPos + 79, topPos + 26, 176, 14, menu.done() * ARROW_WIDTH / menu.needed() + 1, 16);
        }
    }

    @Override
    protected void renderLabels(PoseStack pose, int mouseX, int mouseY) {
        super.renderLabels(pose, mouseX, mouseY);
        if (menu.needed() == 0) {
            return;
        }
        if (menu.hasInput()) {
            font.draw(pose, menu.done() + " / " + menu.needed(), 41, 49, TEXT_COLOR);
            font.draw(pose, menu.material().getDescription(), 41, 60, TEXT_COLOR);
        } else {
            String percent = menu.done() * 100 / menu.needed() + "%";
            font.draw(pose, percent, (imageWidth - font.width(percent)) / 2, 60, TEXT_COLOR);
        }
    }
}
