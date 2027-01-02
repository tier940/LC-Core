package com.github.tier940.legacycraft.integration.logisticspipes.spec.assembly;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import logisticspipes.utils.gui.GuiGraphics;
import logisticspipes.utils.gui.LogisticsBaseGuiScreen;
import logisticspipes.utils.string.StringUtils;

@SideOnly(Side.CLIENT)
public class GuiLPAssemblyTable extends LogisticsBaseGuiScreen {

    /** The energy bar is taken from the LP power provider GUI. */
    private static final ResourceLocation POWER_TEXTURE = new ResourceLocation("logisticspipes",
            "textures/gui/power_junction.png");

    private static final int BAR_X = 85;
    private static final int BAR_Y = 24;
    private static final int BAR_HEIGHT = 59;

    private final ContainerLPAssemblyTable container;

    public GuiLPAssemblyTable(ContainerLPAssemblyTable container) {
        super(176, 220, 0, 0);
        this.container = container;
        inventorySlots = container;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GuiGraphics.drawGuiBackGround(mc, guiLeft, guiTop, right, bottom, zLevel, true);
        for (int i = 0; i < 12; i++) {
            int y = guiTop + ContainerLPAssemblyTable.GRID_Y - 1 + i / 3 * 18;
            drawSlotAt(ContainerLPAssemblyTable.STORAGE_X + i % 3 * 18, y);
            drawSlotAt(ContainerLPAssemblyTable.CANDIDATE_X + i % 3 * 18, y);
        }
        for (int i = 0; i < TileLPAssemblyTable.MATRIX_SIZE; i++) {
            drawSlotAt(ContainerLPAssemblyTable.STORAGE_X + i * 18,
                    guiTop + ContainerLPAssemblyTable.INGREDIENT_Y - 1);
        }
        GuiGraphics.drawPlayerInventoryBackground(mc, guiLeft + 8, guiTop + ContainerLPAssemblyTable.PLAYER_Y);

        if (container.selected >= 0) {
            int x = guiLeft + ContainerLPAssemblyTable.CANDIDATE_X + container.selected % 3 * 18;
            int y = guiTop + ContainerLPAssemblyTable.GRID_Y + container.selected / 3 * 18;
            Gui.drawRect(x - 1, y - 1, x + 17, y + 17, 0xFF2ECC40);
            Gui.drawRect(x, y, x + 16, y + 16, 0xFF8B8B8B);
        }

        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.renderEngine.bindTexture(POWER_TEXTURE);
        drawTexturedModalRect(guiLeft + BAR_X - 1, guiTop + BAR_Y - 1, 9, 10, 7, BAR_HEIGHT + 2);
        int level = container.capacity <= 0 ? 0 :
                (int) ((long) container.energy * BAR_HEIGHT / container.capacity);
        drawTexturedModalRect(guiLeft + BAR_X, guiTop + BAR_Y + BAR_HEIGHT - level,
                176, BAR_HEIGHT - level, 5, level);

        drawCentered(I18n.format(container.tile.getBlockType().getTranslationKey() + ".name"), 6);
        drawCentered(I18n.format("gui.powerprovider.StoredEnergy") + ": " +
                StringUtils.getStringWithSpacesFromInteger(container.energy) + " / " +
                StringUtils.getStringWithSpacesFromInteger(container.capacity) + " RF", 93);
    }

    private void drawSlotAt(int slotX, int y) {
        GuiGraphics.drawSlotBackground(mc, guiLeft + slotX - 1, y);
    }

    /** Draws a centred line, shrunk if it is wider than the window. */
    private void drawCentered(String text, int y) {
        int width = fontRenderer.getStringWidth(text);
        float scale = Math.min(1.0F, (float) (xSize - 10) / width);
        GlStateManager.pushMatrix();
        GlStateManager.translate(guiLeft + (xSize - width * scale) / 2, guiTop + y, 0);
        GlStateManager.scale(scale, scale, 1.0F);
        fontRenderer.drawString(text, 0, 0, 0x404040);
        GlStateManager.popMatrix();
    }
}
