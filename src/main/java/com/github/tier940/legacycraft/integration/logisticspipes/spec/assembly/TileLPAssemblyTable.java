package com.github.tier940.legacycraft.integration.logisticspipes.spec.assembly;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.EnergyStorage;
import network.rs485.logisticspipes.util.FuzzyUtil;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import buildcraft.api.mj.MjAPI;
import buildcraft.api.recipes.AssemblyRecipe;
import buildcraft.api.recipes.IngredientStack;
import buildcraft.lib.recipe.AssemblyRecipeRegistry;
import logisticspipes.api.IRoutedPowerProvider;
import logisticspipes.blocks.crafting.LogisticsCraftingTableTileEntity;
import logisticspipes.network.NewGuiHandler;
import logisticspipes.network.abstractguis.CoordinatesGuiProvider;
import logisticspipes.request.resources.IResource;
import logisticspipes.utils.item.ItemIdentifier;
import logisticspipes.utils.item.ItemIdentifierInventory;
import logisticspipes.utils.item.ItemIdentifierStack;

/**
 * LP crafting table that crafts a BuildCraft assembly recipe.
 *
 * <p>
 * The inherited {@code matrix} holds the ingredients of the selected recipe (with their counts) and
 * {@code resultInv} its output, so crafting pipes treat this like any other LP crafting table.
 */
public class TileLPAssemblyTable extends LogisticsCraftingTableTileEntity implements ILPAssemblyTable {

    public static final int STORAGE_SIZE = 12;
    public static final int MATRIX_SIZE = 9;

    private static final int MIN_CAPACITY = 1_000_000;
    private static final int BUFFERED_CRAFTS = 16;

    private final Buffer energy = new Buffer();
    private ResourceLocation recipeName;

    public TileLPAssemblyTable() {
        inv = new ItemIdentifierInventory(STORAGE_SIZE, "Assembly Resources", 64);
        matrix = new ItemIdentifierInventory(MATRIX_SIZE, "Assembly Ingredients", 64);
        resultInv = new ItemIdentifierInventory(1, "Assembly Result", 64);
    }

    public int getEnergyStored() {
        return energy.getEnergyStored();
    }

    public int getEnergyCapacity() {
        return energy.getMaxEnergyStored();
    }

    /** Recipes that can be made from the items currently stored. */
    public List<Candidate> findCandidates() {
        NonNullList<ItemStack> stored = mergedContents();
        List<AssemblyRecipe> recipes = new ArrayList<>(AssemblyRecipeRegistry.REGISTRY.values());
        recipes.sort(null);

        List<Candidate> candidates = new ArrayList<>();
        for (AssemblyRecipe recipe : recipes) {
            for (ItemStack output : recipe.getOutputs(stored)) {
                if (buildIngredients(recipe, output) != null) {
                    candidates.add(new Candidate(recipe, output));
                }
            }
        }
        return candidates;
    }

    public boolean isSelected(Candidate candidate) {
        return candidate.recipe.getRegistryName().equals(recipeName) &&
                ItemStack.areItemStacksEqual(candidate.output, getSelectedOutput());
    }

    /** Selects the recipe, or clears the selection if it is already selected. */
    public void toggle(Candidate candidate) {
        boolean deselect = isSelected(candidate);
        List<ItemStack> ingredients = deselect ? null : buildIngredients(candidate.recipe, candidate.output);

        recipeName = ingredients == null ? null : candidate.recipe.getRegistryName();
        fuzzyFlags.replaceWith(new BitSet());
        for (int i = 0; i < MATRIX_SIZE; i++) {
            matrix.setInventorySlotContents(i, ingredients != null && i < ingredients.size() ?
                    ingredients.get(i) : ItemStack.EMPTY);
        }
        resultInv.setInventorySlotContents(0, ingredients == null ? ItemStack.EMPTY : candidate.output.copy());
        updateCapacity();
        markDirty();
    }

    @NotNull
    @Override
    public ItemStack getOutput(IResource wanted, IRoutedPowerProvider power) {
        AssemblyRecipe recipe = recipeName == null ? null : AssemblyRecipeRegistry.REGISTRY.get(recipeName);
        ItemStack output = getSelectedOutput();
        if (recipe == null || output.isEmpty()) return ItemStack.EMPTY;
        // Unlike the LP table, NBT has to match: AND/OR gates differ only by NBT.
        if (!wanted.matches(ItemIdentifier.get(output), IResource.MatchSettings.NORMAL)) return ItemStack.EMPTY;

        // The recipe may have been changed or removed by a script since it was selected.
        if (recipe.getOutputPreviews().stream().noneMatch(o -> ItemStack.areItemStacksEqual(o, output)) &&
                recipe.getOutputs(mergedContents()).stream()
                        .noneMatch(o -> ItemStack.areItemStacksEqual(o, output))) {
            return ItemStack.EMPTY;
        }

        int cost = costOf(recipe, output);
        if (energy.getEnergyStored() < cost) return ItemStack.EMPTY;

        int[] used = planConsumption(recipe, output);
        if (used == null) return ItemStack.EMPTY;

        for (int i = 0; i < used.length; i++) {
            if (used[i] > 0) inv.decrStackSize(i, used[i]);
        }
        energy.consume(cost);
        markDirty();
        return output.copy();
    }

    /** @return how many items to take from each storage slot, or null if something is missing */
    private int[] planConsumption(AssemblyRecipe recipe, ItemStack output) {
        int[] used = new int[inv.getSizeInventory()];
        for (int i = 0; i < MATRIX_SIZE; i++) {
            ItemIdentifierStack required = matrix.getIDStackInSlot(i);
            if (required == null) continue;

            int missing = required.getStackSize();
            for (int j = 0; j < used.length && missing > 0; j++) {
                ItemIdentifierStack stored = inv.getIDStackInSlot(j);
                if (stored == null || !matches(i, required.getItem(), stored.getItem())) continue;
                ItemStack stack = stored.getItem().makeNormalStack(1);
                if (recipe.getInputsFor(output).stream().noneMatch(in -> in.ingredient.apply(stack))) continue;

                int take = Math.min(missing, stored.getStackSize() - used[j]);
                used[j] += take;
                missing -= take;
            }
            if (missing > 0) return null;
        }
        return used;
    }

    private boolean matches(int slot, ItemIdentifier required, ItemIdentifier stored) {
        if (isFuzzy()) {
            return FuzzyUtil.INSTANCE.fuzzyMatches(FuzzyUtil.INSTANCE.getter(inputFuzzy(slot)), required, stored);
        }
        return required.equalsForCrafting(stored);
    }

    /** Stored items with equal stacks added up, so that unstackable ingredients can be counted. */
    private NonNullList<ItemStack> mergedContents() {
        NonNullList<ItemStack> merged = NonNullList.create();
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack stack = inv.getStackInSlot(i);
            if (stack.isEmpty()) continue;

            ItemStack same = merged.stream()
                    .filter(s -> ItemStack.areItemsEqual(s, stack) && ItemStack.areItemStackTagsEqual(s, stack))
                    .findFirst().orElse(null);
            if (same == null) {
                merged.add(stack.copy());
            } else {
                same.grow(stack.getCount());
            }
        }
        return merged;
    }

    /** @return the matrix contents for the recipe, or null if it does not fit or an item is not stored */
    @Nullable
    private List<ItemStack> buildIngredients(AssemblyRecipe recipe, ItemStack output) {
        NonNullList<ItemStack> stored = mergedContents();
        List<ItemStack> result = new ArrayList<>();
        for (IngredientStack input : recipe.getInputsFor(output)) {
            ItemStack found = stored.stream()
                    .filter(s -> s.getCount() >= input.count && input.ingredient.apply(s))
                    .findFirst().orElse(null);
            if (found == null) return null;

            for (int left = input.count; left > 0;) {
                ItemStack part = found.copy();
                part.setCount(Math.min(left, Math.min(found.getMaxStackSize(), 64)));
                left -= part.getCount();
                result.add(part);
            }
        }
        return result.size() <= MATRIX_SIZE ? result : null;
    }

    private ItemStack getSelectedOutput() {
        return resultInv.getStackInSlot(0);
    }

    private static int costOf(AssemblyRecipe recipe, ItemStack output) {
        double rf = (double) recipe.getRequiredMicroJoulesFor(output) * MjAPI.rfPerMj / MjAPI.MJ;
        return (int) Math.min(Math.ceil(rf), Integer.MAX_VALUE);
    }

    private void updateCapacity() {
        AssemblyRecipe recipe = recipeName == null ? null : AssemblyRecipeRegistry.REGISTRY.get(recipeName);
        long wanted = recipe == null ? 0 : (long) costOf(recipe, getSelectedOutput()) * BUFFERED_CRAFTS;
        energy.setCapacity((int) Math.max(MIN_CAPACITY, Math.min(wanted, Integer.MAX_VALUE)));
    }

    @Override
    public boolean isFuzzy() {
        return world.getBlockState(pos).getBlock() == LPAssemblyTables.fuzzyTable;
    }

    // The ingredients come from the selected recipe, so the vanilla recipe handling is not used.
    @Override
    public void cacheRecipe() {}

    @Override
    public void cycleRecipe(boolean down) {}

    @Override
    public void handleNEIRecipePacket(NonNullList<ItemStack> content) {}

    @Override
    public CoordinatesGuiProvider getGuiProvider() {
        return NewGuiHandler.getGui(LPAssemblyGuiProvider.class).setTilePos(this);
    }

    @NotNull
    @Override
    public String getName() {
        return "LogisticsAssemblyTable";
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        recipeName = tag.hasKey("assemblyRecipe") ? new ResourceLocation(tag.getString("assemblyRecipe")) : null;
        resultInv.readFromNBT(tag, "result");
        updateCapacity();
        energy.setStored(tag.getInteger("energy"));
    }

    @NotNull
    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        tag = super.writeToNBT(tag);
        if (recipeName != null) tag.setString("assemblyRecipe", recipeName.toString());
        resultInv.writeToNBT(tag, "result");
        tag.setInteger("energy", energy.getEnergyStored());
        return tag;
    }

    @Override
    public boolean hasCapability(@NotNull Capability<?> capability, @Nullable EnumFacing facing) {
        return capability == CapabilityEnergy.ENERGY || super.hasCapability(capability, facing);
    }

    @Nullable
    @Override
    public <T> T getCapability(@NotNull Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityEnergy.ENERGY) return CapabilityEnergy.ENERGY.cast(energy);
        return super.getCapability(capability, facing);
    }

    public static class Candidate {

        public final AssemblyRecipe recipe;
        public final ItemStack output;

        Candidate(AssemblyRecipe recipe, ItemStack output) {
            this.recipe = recipe;
            this.output = output;
        }
    }

    /** Receive-only Forge energy buffer. */
    private class Buffer extends EnergyStorage {

        Buffer() {
            super(MIN_CAPACITY, Integer.MAX_VALUE, 0);
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            int received = super.receiveEnergy(maxReceive, simulate);
            if (!simulate && received > 0) markDirty();
            return received;
        }

        void consume(int amount) {
            energy -= amount;
        }

        void setCapacity(int value) {
            capacity = value;
            energy = Math.min(energy, value);
        }

        void setStored(int value) {
            energy = Math.max(0, Math.min(value, capacity));
        }
    }
}
