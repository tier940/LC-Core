package com.github.tier940.legacycraft.integration.logisticspipes.spec.assembly;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import org.jetbrains.annotations.NotNull;

import logisticspipes.utils.gui.DummyContainer;

/** Laid out like the BuildCraft assembly table: storage on the left, selectable recipes on the right. */
public class ContainerLPAssemblyTable extends DummyContainer {

    static final int STORAGE_X = 8;
    static final int CANDIDATE_X = 116;
    static final int GRID_Y = 18;
    static final int INGREDIENT_Y = 105;
    static final int PLAYER_Y = 138;

    private static final int CANDIDATES = 12;
    private static final int PROPERTIES = 5;

    final TileLPAssemblyTable tile;
    private final InventoryBasic candidateView = new InventoryBasic("candidates", false, CANDIDATES);
    private final int firstCandidateSlot;
    private List<TileLPAssemblyTable.Candidate> candidates = Collections.emptyList();

    private final int[] sent = new int[PROPERTIES];
    int energy;
    int capacity;
    int selected = -1;

    public ContainerLPAssemblyTable(EntityPlayer player, TileLPAssemblyTable tile) {
        super(player.inventory, tile.matrix);
        this.tile = tile;
        Arrays.fill(sent, Integer.MIN_VALUE);

        for (int i = 0; i < TileLPAssemblyTable.STORAGE_SIZE; i++) {
            addNormalSlot(i, tile.inv, STORAGE_X + i % 3 * 18, GRID_Y + i / 3 * 18);
        }
        firstCandidateSlot = inventorySlots.size();
        for (int i = 0; i < CANDIDATES; i++) {
            addUnmodifiableSlot(i, candidateView, CANDIDATE_X + i % 3 * 18, GRID_Y + i / 3 * 18);
        }
        for (int i = 0; i < TileLPAssemblyTable.MATRIX_SIZE; i++) {
            if (tile.isFuzzy()) {
                addFuzzyUnmodifiableSlot(i, tile.matrix, STORAGE_X + i * 18, INGREDIENT_Y, tile.inputFuzzy(i));
            } else {
                addUnmodifiableSlot(i, tile.matrix, STORAGE_X + i * 18, INGREDIENT_Y);
            }
        }
        addNormalSlotsForPlayerInventory(8, PLAYER_Y);
    }

    @NotNull
    @Override
    public ItemStack slotClick(int slotId, int mouseButton, @NotNull ClickType type, @NotNull EntityPlayer player) {
        int index = slotId - firstCandidateSlot;
        if (index < 0 || index >= CANDIDATES) {
            return super.slotClick(slotId, mouseButton, type, player);
        }
        if (!player.world.isRemote && type == ClickType.PICKUP && index < candidates.size()) {
            tile.toggle(candidates.get(index));
        }
        return player.inventory.getItemStack();
    }

    @Override
    public void detectAndSendChanges() {
        candidates = tile.findCandidates();
        int selectedNow = -1;
        for (int i = 0; i < CANDIDATES; i++) {
            ItemStack stack = ItemStack.EMPTY;
            if (i < candidates.size()) {
                stack = candidates.get(i).output.copy();
                if (tile.isSelected(candidates.get(i))) selectedNow = i;
            }
            Slot slot = inventorySlots.get(firstCandidateSlot + i);
            if (!ItemStack.areItemStacksEqual(slot.getStack(), stack)) {
                candidateView.setInventorySlotContents(i, stack);
            }
        }
        super.detectAndSendChanges();

        // Window properties are 16 bit, so the energy values are sent in two halves.
        int stored = tile.getEnergyStored();
        int max = tile.getEnergyCapacity();
        int[] values = { stored >>> 16, stored & 0xFFFF, max >>> 16, max & 0xFFFF, selectedNow };
        for (int i = 0; i < PROPERTIES; i++) {
            if (values[i] == sent[i]) continue;
            for (IContainerListener listener : listeners) {
                listener.sendWindowProperty(this, i, values[i]);
            }
            sent[i] = values[i];
        }
    }

    @Override
    public void updateProgressBar(int id, int data) {
        int half = data & 0xFFFF;
        switch (id) {
            case 0:
                energy = half << 16 | energy & 0xFFFF;
                break;
            case 1:
                energy = energy & 0xFFFF0000 | half;
                break;
            case 2:
                capacity = half << 16 | capacity & 0xFFFF;
                break;
            case 3:
                capacity = capacity & 0xFFFF0000 | half;
                break;
            case 4:
                selected = (short) data;
                break;
            default:
                break;
        }
    }
}
