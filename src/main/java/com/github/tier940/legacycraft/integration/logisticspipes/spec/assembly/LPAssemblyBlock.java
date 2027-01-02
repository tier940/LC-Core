package com.github.tier940.legacycraft.integration.logisticspipes.spec.assembly;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import org.jetbrains.annotations.NotNull;

import logisticspipes.blocks.LogisticsSolidBlock;

/** Same look and behaviour as the LP crafting table; only the tile entity differs. */
public class LPAssemblyBlock extends LogisticsSolidBlock {

    public LPAssemblyBlock() {
        super(LogisticsSolidBlock.Type.LOGISTICS_AUTOCRAFTING_TABLE);
    }

    @Override
    public TileEntity createTileEntity(@NotNull World world, @NotNull IBlockState state) {
        return new TileLPAssemblyTable();
    }
}
