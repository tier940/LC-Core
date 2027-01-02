package com.github.tier940.legacycraft.integration.logisticspipes.spec.assembly;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;

import logisticspipes.network.abstractguis.CoordinatesGuiProvider;
import logisticspipes.network.abstractguis.GuiProvider;

public class LPAssemblyGuiProvider extends CoordinatesGuiProvider {

    public LPAssemblyGuiProvider(int id) {
        super(id);
    }

    @Override
    public Object getClientGui(EntityPlayer player) {
        return new GuiLPAssemblyTable(new ContainerLPAssemblyTable(player, tile(player)));
    }

    @Override
    public Container getContainer(EntityPlayer player) {
        return new ContainerLPAssemblyTable(player, tile(player));
    }

    @Override
    public GuiProvider template() {
        return new LPAssemblyGuiProvider(getId());
    }

    private TileLPAssemblyTable tile(EntityPlayer player) {
        return getTileAs(player.world, TileLPAssemblyTable.class);
    }
}
