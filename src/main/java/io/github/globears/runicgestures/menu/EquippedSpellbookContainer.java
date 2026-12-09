package io.github.globears.runicgestures.menu;

import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The player's equipped Curios spellbook slot, exposed as a vanilla {@link Container}.
 *
 * <p>This lets a menu slot show (and edit) the worn spellbook without moving the item out of
 * the Curios slot, which is how Iron's inscription table does it. {@link Utils#getPlayerSpellbookStack}
 * returns the live {@link ItemStack} instance held by the Curios handler, so data component edits
 * made through the slot (gesture templates) apply to the equipped book directly; no write-back or
 * extra synchronisation is needed.
 */
public class EquippedSpellbookContainer implements Container {
    private final Player player;

    public EquippedSpellbookContainer(Player player) {
        this.player = player;
    }

    /** The live stack from the Curios handler (not a copy), so component changes stick. */
    private ItemStack equipped() {
        ItemStack stack = Utils.getPlayerSpellbookStack(this.player);
        return stack == null ? ItemStack.EMPTY : stack;
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return equipped().isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot == 0 ? equipped() : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack current = getItem(slot);
        if (current.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        int takenCount = Math.min(amount, current.getCount());
        ItemStack taken = current.copyWithCount(takenCount);
        int left = current.getCount() - takenCount;
        setItem(slot, left <= 0 ? ItemStack.EMPTY : current.copyWithCount(left));
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack current = getItem(slot);
        if (current.isEmpty()) {
            return ItemStack.EMPTY;
        }
        setItem(slot, ItemStack.EMPTY);
        return current;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot == 0) {
            // Taking the book out unequips it; placing one equips it into the Curios slot.
            Utils.setPlayerSpellbookStack(this.player, stack);
        }
    }

    @Override
    public void setChanged() {
        // The stack lives in the Curios handler; Curios detects changes on its next tick and
        // handles syncing/persistence itself.
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public void clearContent() {
        setItem(0, ItemStack.EMPTY);
    }
}