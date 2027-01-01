package com.github.tier940.legacycraft.mixins.logisticspipes;

import net.minecraft.client.gui.FontRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.github.tier940.legacycraft.integration.logisticspipes.StackSizeText;

import logisticspipes.utils.item.ItemStackRenderer;

@Mixin(value = ItemStackRenderer.class, remap = false)
public abstract class MixinStackSizeDisplay {

    @Redirect(method = "renderInGui",
              at = @At(value = "INVOKE",
                       target = "Lnetwork/rs485/logisticspipes/util/TextUtil;getThreeDigitFormattedNumber(JZ)Ljava/lang/String;"))
    private String legacycraft$formatCount(long count, boolean showOne) {
        return StackSizeText.format(count, showOne);
    }

    @Redirect(method = "renderInGui",
              at = @At(value = "INVOKE",
                       target = "Llogisticspipes/utils/gui/SimpleGraphics;drawStringWithTranslatedShadow(Lnet/minecraft/client/gui/FontRenderer;Ljava/lang/String;III)I"))
    private int legacycraft$drawCount(FontRenderer font, String text, int x, int y, int color) {
        return StackSizeText.draw(font, text, x, y, color);
    }
}
