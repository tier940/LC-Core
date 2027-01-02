package com.github.tier940.legacycraft.integration.logisticspipes.spec.assembly;

import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.registries.IForgeRegistry;

import com.github.tier940.legacycraft.api.util.Mods;

import logisticspipes.LPBlocks;
import logisticspipes.LPItems;
import logisticspipes.blocks.BlockDummy;
import logisticspipes.blocks.LogisticsSolidBlock;
import logisticspipes.items.LogisticsSolidBlockItem;
import logisticspipes.network.NewGuiHandler;

/** Registration of the assembly tables. Only used when BuildCraft Silicon is installed. */
public final class LPAssemblyTables {

    public static LPAssemblyBlock table;
    public static LPAssemblyBlock fuzzyTable;

    private LPAssemblyTables() {}

    public static void registerBlocks(IForgeRegistry<Block> registry) {
        table = createBlock("assembly_table");
        fuzzyTable = createBlock("assembly_table_fuzzy");
        registry.registerAll(table, fuzzyTable);
        GameRegistry.registerTileEntity(TileLPAssemblyTable.class,
                Mods.LogisticsPipes.getResource("assembly_table"));
    }

    public static void registerItems(IForgeRegistry<Item> registry) {
        registry.registerAll(createItem(table), createItem(fuzzyTable));
    }

    public static void registerRecipes(IForgeRegistry<IRecipe> registry) {
        Item assemblyTable = Item.REGISTRY.getObject(Mods.BuildCraftSilicon.getResource("assembly_table"));
        if (assemblyTable == null) return;

        registry.register(new ShapedOreRecipe(null, table,
                " A ", "WFW", " P ",
                'A', assemblyTable,
                'W', "plankWood",
                'F', LPBlocks.frame,
                'P', Blocks.PISTON)
                        .setRegistryName(Mods.LogisticsPipes.getResource("assembly_table")));
        registry.register(new ShapedOreRecipe(null, fuzzyTable,
                "C", "T",
                'C', LPItems.chipBasic,
                'T', table)
                        .setRegistryName(Mods.LogisticsPipes.getResource("assembly_table_fuzzy")));
    }

    /** LP finds GUIs by scanning its own package, so ours has to be appended to its list by hand. */
    public static void registerGui() {
        LPAssemblyGuiProvider provider = new LPAssemblyGuiProvider(NewGuiHandler.guilist.size());
        NewGuiHandler.guilist.add(provider);
        NewGuiHandler.guimap.put(LPAssemblyGuiProvider.class, provider);
    }

    private static LPAssemblyBlock createBlock(String name) {
        // The LogisticsSolidBlock constructor claims a legacy meta id; give it back to the LP block.
        int meta = LogisticsSolidBlock.Type.LOGISTICS_AUTOCRAFTING_TABLE.getMeta();
        Map<Integer, LogisticsSolidBlock> blockMap = ReflectionHelper.getPrivateValue(BlockDummy.class, null,
                "updateBlockMap");
        LogisticsSolidBlock original = blockMap.get(meta);
        LPAssemblyBlock block = new LPAssemblyBlock();
        if (original != null) blockMap.put(meta, original);

        ResourceLocation id = Mods.LogisticsPipes.getResource(name);
        block.setRegistryName(id);
        block.setTranslationKey(id.getNamespace() + "." + id.getPath());
        return block;
    }

    private static Item createItem(LPAssemblyBlock block) {
        int meta = LogisticsSolidBlock.Type.LOGISTICS_AUTOCRAFTING_TABLE.getMeta();
        LogisticsSolidBlockItem original = BlockDummy.updateItemMap.get(meta);
        LogisticsSolidBlockItem item = new LogisticsSolidBlockItem(block);
        if (original != null) BlockDummy.updateItemMap.put(meta, original);

        item.setRegistryName(block.getRegistryName());
        item.setTranslationKey(block.getRegistryName().getNamespace() + "." + block.getRegistryName().getPath());
        return item;
    }
}
