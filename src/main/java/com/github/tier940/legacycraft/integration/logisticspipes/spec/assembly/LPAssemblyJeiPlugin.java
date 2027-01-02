package com.github.tier940.legacycraft.integration.logisticspipes.spec.assembly;

import net.minecraft.item.ItemStack;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.JEIPlugin;

/** Shows the tables as catalysts of BuildCraft's assembly category. */
@JEIPlugin
public class LPAssemblyJeiPlugin implements IModPlugin {

    private static final String BC_ASSEMBLY_CATEGORY = "buildcraft-compat:silicon.assembly";

    @Override
    public void register(IModRegistry registry) {
        if (LPAssemblyTables.table == null) return;
        registry.addRecipeCatalyst(new ItemStack(LPAssemblyTables.table), BC_ASSEMBLY_CATEGORY);
        registry.addRecipeCatalyst(new ItemStack(LPAssemblyTables.fuzzyTable), BC_ASSEMBLY_CATEGORY);
    }
}
