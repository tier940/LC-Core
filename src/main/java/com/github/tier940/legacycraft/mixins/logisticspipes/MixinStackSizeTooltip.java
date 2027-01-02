package com.github.tier940.legacycraft.mixins.logisticspipes;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import logisticspipes.utils.gui.GuiGraphics;

/** Shows the exact item count on hover. LP only does so while Ctrl is held. */
@Mixin(value = GuiGraphics.class, remap = false)
public abstract class MixinStackSizeTooltip {

    // The only key checks in this method are left and right Ctrl, guarding the count line
    @Redirect(method = "displayItemToolTip([Ljava/lang/Object;FIIZ)V",
              at = @At(value = "INVOKE", target = "Lorg/lwjgl/input/Keyboard;isKeyDown(I)Z"))
    private static boolean legacycraft$alwaysShowCount(int key) {
        return true;
    }
}
