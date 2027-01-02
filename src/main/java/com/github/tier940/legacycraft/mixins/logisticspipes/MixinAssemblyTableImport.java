package com.github.tier940.legacycraft.mixins.logisticspipes;

import net.minecraft.tileentity.TileEntity;
import network.rs485.logisticspipes.inventory.IItemIdentifierInventory;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.github.tier940.legacycraft.integration.logisticspipes.spec.assembly.ILPAssemblyTable;

import logisticspipes.blocks.crafting.LogisticsCraftingTableTileEntity;
import logisticspipes.proxy.recipeproviders.LogisticsCraftingTable;

/** LP imports one item per crafting table slot; assembly tables need the counts kept. */
@Mixin(value = LogisticsCraftingTable.class, remap = false)
public class MixinAssemblyTableImport {

    @Inject(method = "importRecipe", at = @At("RETURN"))
    private void legacycraft$keepCounts(TileEntity tile, IItemIdentifierInventory inventory,
                                        CallbackInfoReturnable<Boolean> cir) {
        if (!(tile instanceof ILPAssemblyTable) || !cir.getReturnValueZ()) return;

        LogisticsCraftingTableTileEntity bench = (LogisticsCraftingTableTileEntity) tile;
        for (int i = 0; i < bench.matrix.getSizeInventory() && i < inventory.getSizeInventory() - 2; i++) {
            inventory.setInventorySlotContents(i, bench.matrix.getStackInSlot(i));
        }
    }
}
