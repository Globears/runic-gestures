package com.example.runicgestures.menu;

import com.example.runicgestures.block.RuneTableBlockEntity;
import com.example.runicgestures.registry.ModBlocks;
import com.example.runicgestures.registry.ModMenus;
import com.example.runicgestures.registry.ModTags;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.jetbrains.annotations.NotNull;

public class RuneTableMenu extends AbstractContainerMenu {
    /** Menu-space position of the spellbook slot (top-left of the 16x16 item). */
    public static final int BOOK_SLOT_X = 16;
    public static final int BOOK_SLOT_Y = 16;

    private final ContainerLevelAccess access;
    private final RuneTableBlockEntity blockEntity;
    private final IItemHandler itemHandler;
    private final Slot spellbookSlot;

    public RuneTableMenu(int containerId, Inventory inventory, FriendlyByteBuf buffer) {
        this(containerId, inventory, inventory.player.level().getBlockEntity(buffer.readBlockPos()));
    }

    public RuneTableMenu(int containerId, Inventory inventory, BlockEntity entity) {
        super(ModMenus.RUNE_DRAWING_TABLE.get(), containerId);
        this.blockEntity = entity instanceof RuneTableBlockEntity table ? table : null;
        this.access = this.blockEntity != null
                ? ContainerLevelAccess.create(inventory.player.level(), this.blockEntity.getBlockPos())
                : ContainerLevelAccess.NULL;
        this.itemHandler = this.blockEntity != null
                ? this.blockEntity.getItemHandler()
                : new ItemStackHandler(1);

        this.spellbookSlot = new SlotItemHandler(this.itemHandler, 0, BOOK_SLOT_X, BOOK_SLOT_Y) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return stack.is(ModTags.SPELLBOOKS) && ISpellContainer.isSpellContainer(stack);
            }
        };
        addSlot(this.spellbookSlot);

        addPlayerInventory(inventory);
        addPlayerHotbar(inventory);
    }

    public RuneTableBlockEntity getBlockEntity() {
        return blockEntity;
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    public Slot getSpellbookSlot() {
        return spellbookSlot;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return stillValid(access, player, ModBlocks.RUNE_DRAWING_TABLE.get());
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index == 0) {
                if (!this.moveItemStackTo(stack, 1, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
                slot.setChanged();
            } else if (this.spellbookSlot.mayPlace(stack)) {
                if (!this.moveItemStackTo(stack, 0, 1, false)) {
                    return ItemStack.EMPTY;
                }
                slot.setChanged();
            } else {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return result;
    }

    private void addPlayerInventory(Inventory inventory) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 184 + row * 18));
            }
        }
    }

    private void addPlayerHotbar(Inventory inventory) {
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 244));
        }
    }
}