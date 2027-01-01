package com.github.tier940.legacycraft.mixins.logisticspipes;

import net.minecraft.client.gui.FontRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.github.tier940.legacycraft.integration.logisticspipes.StackSizeText;

@Mixin(targets = "logisticspipes.gui.popup.RequestMonitorPopup", remap = false)
public abstract class MixinRequestMonitorStackSize {

    @Redirect(method = "renderItemAt",
              at = @At(value = "INVOKE",
                       target = "Lnetwork/rs485/logisticspipes/util/TextUtil;getThreeDigitFormattedNumber(JZ)Ljava/lang/String;"))
    private String legacycraft$formatCount(long count, boolean showOne) {
        return StackSizeText.format(count, showOne);
    }

    @Redirect(method = "renderItemAt",
              at = @At(value = "INVOKE",
                       target = "Lnet/minecraft/client/gui/FontRenderer;drawStringWithShadow(Ljava/lang/String;FFI)I",
                       remap = true))
    private int legacycraft$drawCount(FontRenderer font, String text, float x, float y, int color) {
        return StackSizeText.draw(font, text, x, y, color);
    }
}
