package com.github.tier940.legacycraft.integration.logisticspipes;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import network.rs485.logisticspipes.util.TextUtil;

/** Draws Logistics Pipes item counts the way AE2 does with its large terminal font. */
public final class StackSizeText {

    private static final float SCALE = 0.85f;

    private StackSizeText() {}

    public static String format(long count, boolean showOne) {
        // Below 1000 keep LP's own text, including hiding a single item
        if (count < 1000) return TextUtil.getThreeDigitFormattedNumber(count, showOne);

        int unit = 0;
        while (count >= 1000) {
            count /= 1000;
            unit++;
        }
        // At most 3 characters: 150,000 -> ".1M"
        return count >= 100 ? "." + count / 100 + "KMGTPE".charAt(unit) : count + "" + "KMGTPE".charAt(unit - 1);
    }

    /** Takes LP's own position: x = slot x + 17 - text width, y = slot y + 9. */
    public static int draw(FontRenderer font, String text, float x, float y, int color) {
        float right = x + font.getStringWidth(text) - 1;
        float bottom = y + 7;

        GlStateManager.pushMatrix();
        GlStateManager.scale(SCALE, SCALE, 1.0f);
        int result = font.drawStringWithShadow(text, (right - font.getStringWidth(text) * SCALE) / SCALE,
                (bottom - 7.0f * SCALE) / SCALE, color);
        GlStateManager.popMatrix();
        return result;
    }
}
