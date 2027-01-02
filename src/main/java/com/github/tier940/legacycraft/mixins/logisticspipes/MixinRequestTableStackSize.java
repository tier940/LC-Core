package com.github.tier940.legacycraft.mixins.logisticspipes;

import net.minecraft.client.gui.FontRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.github.tier940.legacycraft.integration.logisticspipes.StackSizeText;

@Mixin(targets = "logisticspipes.gui.orderer.GuiRequestTable$1", remap = false)
public abstract class MixinRequestTableStackSize {

    @Redirect(method = "renderForeground",
              at = @At(value = "INVOKE",
                       target = "Lnetwork/rs485/logisticspipes/util/TextUtil;getThreeDigitFormattedNumber(JZ)Ljava/lang/String;"))
    private String legacycraft$formatCount(long count, boolean showOne) {
        return StackSizeText.format(count, showOne);
    }

    // Ordinal 1 is a text label, not a count
    @Redirect(method = "renderForeground",
              at = @At(value = "INVOKE",
                       target = "Lnet/minecraft/client/gui/FontRenderer;drawStringWithShadow(Ljava/lang/String;FFI)I",
                       ordinal = 0,
                       remap = true))
    private int legacycraft$drawResultCount(FontRenderer font, String text, float x, float y, int color) {
        return StackSizeText.draw(font, text, x, y, color);
    }

    @Redirect(method = "renderForeground",
              at = @At(value = "INVOKE",
                       target = "Lnet/minecraft/client/gui/FontRenderer;drawStringWithShadow(Ljava/lang/String;FFI)I",
                       ordinal = 2,
                       remap = true))
    private int legacycraft$drawIngredientCount(FontRenderer font, String text, float x, float y, int color) {
        return StackSizeText.draw(font, text, x, y, color);
    }
}
