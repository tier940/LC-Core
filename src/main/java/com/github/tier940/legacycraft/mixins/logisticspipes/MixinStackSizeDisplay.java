package com.github.tier940.legacycraft.mixins.logisticspipes;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import network.rs485.logisticspipes.util.TextUtil;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import logisticspipes.utils.item.ItemStackRenderer;

/** Draws item counts the way AE2 does with its large terminal font. */
@Mixin(value = ItemStackRenderer.class, remap = false)
public abstract class MixinStackSizeDisplay {

    @Unique
    private static final float SCALE = 0.85f;

    @Redirect(method = "renderInGui",
              at = @At(value = "INVOKE",
                       target = "Lnetwork/rs485/logisticspipes/util/TextUtil;getThreeDigitFormattedNumber(JZ)Ljava/lang/String;"))
    private String legacycraft$formatCount(long count, boolean showOne) {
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

    @Redirect(method = "renderInGui",
              at = @At(value = "INVOKE",
                       target = "Llogisticspipes/utils/gui/SimpleGraphics;drawStringWithTranslatedShadow(Lnet/minecraft/client/gui/FontRenderer;Ljava/lang/String;III)I"))
    private int legacycraft$drawCount(FontRenderer font, String text, int x, int y, int color) {
        // LP passes x = slot x + 17 - text width, y = slot y + 9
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
