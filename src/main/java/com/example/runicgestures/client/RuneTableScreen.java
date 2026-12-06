package com.example.runicgestures.client;

import com.example.runicgestures.menu.RuneTableMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class RuneTableScreen extends AbstractContainerScreen<RuneTableMenu> {
    public RuneTableScreen(RuneTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        guiGraphics.fill(x, y, x + this.imageWidth, y + this.imageHeight, 0xFF1B1622);
        guiGraphics.fill(x + 3, y + 3, x + this.imageWidth - 3, y + this.imageHeight - 3, 0xFF2B2435);

        for (Slot slot : this.menu.slots) {
            drawSlotFrame(guiGraphics, x + slot.x - 2, y + slot.y - 2, 0xFF6B5A86);
        }

        Slot bookSlot = this.menu.getSpellbookSlot();
        drawSlotFrame(guiGraphics, x + bookSlot.x - 3, y + bookSlot.y - 3, 0xFF9B7BD0);

        guiGraphics.fill(x + 8, y + 56, x + this.imageWidth - 8, y + 70, 0xFF1A1422);
        guiGraphics.drawString(this.font, Component.translatable("gui.runic_gestures.m0_canvas"),
                x + 12, y + 59, 0xFFB9A7D9, false);
    }

    private void drawSlotFrame(GuiGraphics guiGraphics, int x, int y, int borderColor) {
        guiGraphics.fill(x, y, x + 22, y + 22, 0xFF120E18);
        guiGraphics.fill(x, y, x + 22, y + 1, borderColor);
        guiGraphics.fill(x, y + 21, x + 22, y + 22, borderColor);
        guiGraphics.fill(x, y, x + 1, y + 22, borderColor);
        guiGraphics.fill(x + 21, y, x + 22, y + 22, borderColor);
        guiGraphics.fill(x + 1, y + 1, x + 21, y + 2, 0xFF3A2E4A);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, 8, 6, 0xFFE6D8FF, false);
        guiGraphics.drawString(this.font, Component.translatable("container.inventory"),
                8, this.imageHeight - 94, 0xFFE6D8FF, false);
    }
}