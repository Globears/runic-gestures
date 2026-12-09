package io.github.globears.runicgestures.client;

import io.github.globears.runicgestures.gesture.GestureProcessing;
import io.github.globears.runicgestures.gesture.GestureTemplate;
import io.github.globears.runicgestures.gesture.Point2;
import io.github.globears.runicgestures.menu.RuneTableMenu;
import io.github.globears.runicgestures.network.SaveGesturePacket;
import io.github.globears.runicgestures.registry.ModDataComponents;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import io.redspace.ironsspellbooks.api.spells.SpellSlot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Rune drawing table GUI.
 *
 * <p>Left column: spellbook slot plus one labelled cell per occupied spell slot.
 * Centre: a square drawing canvas in normalized coordinates ({@code x} right, {@code y} up,
 * both in {@code [-1, 1]}) shared with the casting-time stroke. Bottom: Save / Clear.
 *
 * <p>Save semantics: an empty draft (press Clear, then Save) deletes the slot's gesture.
 * Switching slots discards the unsaved draft.
 */
public class RuneTableScreen extends AbstractContainerScreen<RuneTableMenu> {
    private static final int CANVAS_X = 112;
    private static final int CANVAS_Y = 20;
    private static final int CANVAS_SIZE = 128;
    private static final int BUTTON_Y = 152;
    private static final int BUTTON_W = 62;
    private static final int BUTTON_H = 18;
    private static final int SAVE_X = CANVAS_X;
    private static final int CLEAR_X = CANVAS_X + BUTTON_W + 4;
    private static final int STATUS_X = CANVAS_X;
    private static final int STATUS_Y = 174;

    private static final int SPELL_LIST_X = 12;
    private static final int SPELL_LIST_Y = 48;
    private static final int SPELL_CELL = 18;
    private static final int SPELL_COLS = 3;
    private static final int SPELL_ROWS = 7;

    private static final double MIN_DRAFT_LENGTH = 0.15;
    private static final int MAX_DRAFT_POINTS = 4096;
    private static final double MIN_POINT_DISTANCE_SQR = 0.02 * 0.02;

    private static final int COLOR_TEXT = 0xFFE6D8FF;
    private static final int COLOR_TEXT_DIM = 0xFFB9A7D9;
    private static final int COLOR_WARN = 0xFFFF8A7A;
    private static final int COLOR_GOOD = 0xFF9BE39B;
    private static final int COLOR_SAVED_STROKE = 0xFF9B7BD0;
    private static final int COLOR_DRAFT_STROKE = 0xFFFFD166;
    private static final int COLOR_STALE_STROKE = 0xFF8A5A5A;
    private static final int COLOR_PANEL = 0xFF1B1622;
    private static final int COLOR_PANEL_INNER = 0xFF2B2435;
    private static final int COLOR_FRAME = 0xFF6B5A86;
    private static final int COLOR_FRAME_SELECTED = 0xFFFFC857;
    private static final int COLOR_SLOT_BG = 0xFF120E18;

    private final List<Point2> draft = new ArrayList<>();
    private boolean hasDraft;
    private boolean drawing;
    private int selectedSlot = -1;
    private Component status = Component.empty();
    private int statusColor = COLOR_TEXT_DIM;

    public RuneTableScreen(RuneTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 320;
        this.imageHeight = 268;
    }

    @Override
    protected void init() {
        super.init();
        ensureSelectionValid();
    }

    // ------------------------------------------------------------------ data

    private ISpellContainer spellContainer() {
        ItemStack book = this.menu.getSpellbookSlot().getItem();
        if (book.isEmpty() || !ISpellContainer.isSpellContainer(book)) {
            return null;
        }
        return ISpellContainer.get(book);
    }

    private List<SpellSlot> spells() {
        ISpellContainer container = spellContainer();
        return container == null ? List.of() : container.getActiveSpells();
    }

    private ItemStack spellbook() {
        return this.menu.getSpellbookSlot().getItem();
    }

    private String currentSpellId(int slotIndex) {
        ISpellContainer container = spellContainer();
        if (container == null) {
            return null;
        }
        SpellData data = container.getSpellAtIndex(slotIndex);
        if (data == SpellData.EMPTY || data.getSpell() == null) {
            return null;
        }
        return data.getSpell().getSpellId();
    }

    private GestureTemplate templateFor(int slotIndex) {
        ItemStack book = spellbook();
        if (book.isEmpty()) {
            return null;
        }
        return ModDataComponents.getTemplate(book, slotIndex).orElse(null);
    }

    private boolean isStale(int slotIndex) {
        GestureTemplate template = templateFor(slotIndex);
        if (template == null) {
            return false;
        }
        String current = currentSpellId(slotIndex);
        return current == null || !current.equals(template.spellId());
    }

    private void ensureSelectionValid() {
        List<SpellSlot> spells = spells();
        boolean present = spells.stream().anyMatch(spell -> spell.index() == selectedSlot);
        if (!present) {
            selectedSlot = spells.isEmpty() ? -1 : spells.get(0).index();
            draft.clear();
            hasDraft = false;
            drawing = false;
        }
    }

    // --------------------------------------------------------------- render

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        ensureSelectionValid();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderSpellCells(guiGraphics, mouseX, mouseY);
        renderCanvasStroke(guiGraphics);
        renderButtons(guiGraphics, mouseX, mouseY);
        renderStatus(guiGraphics);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        guiGraphics.fill(x, y, x + this.imageWidth, y + this.imageHeight, COLOR_PANEL);
        guiGraphics.fill(x + 3, y + 3, x + this.imageWidth - 3, y + this.imageHeight - 3, COLOR_PANEL_INNER);

        // Frames for every real menu slot (book slot and player inventory).
        for (Slot slot : this.menu.slots) {
            if (slot == this.menu.getSpellbookSlot()) {
                continue;
            }
            drawSlotFrame(guiGraphics, x + slot.x - 1, y + slot.y - 1, COLOR_FRAME);
        }
        Slot bookSlot = this.menu.getSpellbookSlot();
        drawSlotFrame(guiGraphics, x + bookSlot.x - 1, y + bookSlot.y - 1, COLOR_FRAME_SELECTED);

        // Canvas panel and grid.
        int cx = x + CANVAS_X;
        int cy = y + CANVAS_Y;
        guiGraphics.fill(cx - 2, cy - 2, cx + CANVAS_SIZE + 2, cy + CANVAS_SIZE + 2, 0xFF120E18);
        guiGraphics.fill(cx, cy, cx + CANVAS_SIZE, cy + CANVAS_SIZE, 0xFF0E0B13);
        for (int i = 1; i < 8; i++) {
            int offset = i * (CANVAS_SIZE / 8);
            guiGraphics.fill(cx + offset, cy, cx + offset + 1, cy + CANVAS_SIZE, 0xFF201A2B);
            guiGraphics.fill(cx, cy + offset, cx + CANVAS_SIZE, cy + offset + 1, 0xFF201A2B);
        }
        int half = CANVAS_SIZE / 2;
        guiGraphics.fill(cx + half, cy, cx + half + 1, cy + CANVAS_SIZE, 0xFF3A2E4A);
        guiGraphics.fill(cx, cy + half, cx + CANVAS_SIZE, cy + half + 1, 0xFF3A2E4A);

        int border = COLOR_FRAME;
        guiGraphics.fill(cx - 2, cy - 2, cx + CANVAS_SIZE + 2, cy - 1, border);
        guiGraphics.fill(cx - 2, cy + CANVAS_SIZE + 1, cx + CANVAS_SIZE + 2, cy + CANVAS_SIZE + 2, border);
        guiGraphics.fill(cx - 2, cy - 2, cx - 1, cy + CANVAS_SIZE + 2, border);
        guiGraphics.fill(cx + CANVAS_SIZE + 1, cy - 2, cx + CANVAS_SIZE + 2, cy + CANVAS_SIZE + 2, border);

        guiGraphics.drawString(this.font, Component.translatable("gui.runic_gestures.hint_direction"),
                cx, y + 8, COLOR_TEXT_DIM, false);
    }

    private void renderSpellCells(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        List<SpellSlot> spells = spells();
        for (int i = 0; i < spells.size() && i < SPELL_COLS * SPELL_ROWS; i++) {
            SpellSlot spell = spells.get(i);
            int cellX = this.leftPos + cellX(i);
            int cellY = this.topPos + cellY(i);
            boolean selected = spell.index() == selectedSlot;

            int border = selected ? COLOR_FRAME_SELECTED : COLOR_FRAME;
            guiGraphics.fill(cellX - 1, cellY - 1, cellX + 17, cellY + 17, border);
            guiGraphics.fill(cellX, cellY, cellX + 16, cellY + 16, COLOR_SLOT_BG);

            ResourceLocation icon = spell.spellData().getSpell().getSpellIconResource();
            guiGraphics.blit(icon, cellX, cellY, 0, 0, 16, 16, 16, 16);

            if (isStale(spell.index())) {
                guiGraphics.drawString(this.font, "!", cellX + 12, cellY - 2, COLOR_WARN, true);
            }
        }

        SpellSlot hovered = hoveredSpell(mouseX, mouseY);
        if (hovered != null) {
            guiGraphics.renderTooltip(this.font, hovered.spellData().getDisplayName(), mouseX, mouseY);
        }
    }

    private void renderCanvasStroke(GuiGraphics guiGraphics) {
        List<Point2> points = displayedPoints();
        if (points.isEmpty()) {
            return;
        }

        boolean stale = !hasDraft && selectedSlot >= 0 && isStale(selectedSlot);
        int color = hasDraft ? COLOR_DRAFT_STROKE : (stale ? COLOR_STALE_STROKE : COLOR_SAVED_STROKE);
        drawPolyline(guiGraphics, points, color);

        if (points.size() >= 2) {
            drawStartArrow(guiGraphics, points.get(0), points.get(1), color);
        }
        drawEndDot(guiGraphics, points.get(points.size() - 1), color);
    }

    private List<Point2> displayedPoints() {
        if (selectedSlot < 0) {
            return List.of();
        }
        if (hasDraft) {
            return draft;
        }
        GestureTemplate template = templateFor(selectedSlot);
        return template == null ? List.of() : template.points();
    }

    private void renderButtons(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        drawButton(guiGraphics, SAVE_X, BUTTON_Y, BUTTON_W, BUTTON_H,
                inside(mouseX, mouseY, SAVE_X, BUTTON_Y, BUTTON_W, BUTTON_H));
        drawButton(guiGraphics, CLEAR_X, BUTTON_Y, BUTTON_W, BUTTON_H,
                inside(mouseX, mouseY, CLEAR_X, BUTTON_Y, BUTTON_W, BUTTON_H));

        guiGraphics.drawCenteredString(this.font, Component.translatable("gui.runic_gestures.save"),
                this.leftPos + SAVE_X + BUTTON_W / 2, this.topPos + BUTTON_Y + 5, COLOR_TEXT);
        guiGraphics.drawCenteredString(this.font, Component.translatable("gui.runic_gestures.clear"),
                this.leftPos + CLEAR_X + BUTTON_W / 2, this.topPos + BUTTON_Y + 5, COLOR_TEXT);
    }

    private void drawButton(GuiGraphics guiGraphics, int x, int y, int width, int height, boolean hovered) {
        int bx = this.leftPos + x;
        int by = this.topPos + y;
        guiGraphics.fill(bx, by, bx + width, by + height, hovered ? 0xFF4A3B63 : 0xFF3A2E4A);
        guiGraphics.fill(bx, by, bx + width, by + 1, COLOR_FRAME_SELECTED);
        guiGraphics.fill(bx, by + height - 1, bx + width, by + height, COLOR_FRAME_SELECTED);
        guiGraphics.fill(bx, by, bx + 1, by + height, COLOR_FRAME_SELECTED);
        guiGraphics.fill(bx + width - 1, by, bx + width, by + height, COLOR_FRAME_SELECTED);
    }

    private void renderStatus(GuiGraphics guiGraphics) {
        Component text;
        int color;
        if (!status.getString().isEmpty()) {
            text = status;
            color = statusColor;
        } else if (selectedSlot < 0) {
            text = Component.translatable("gui.runic_gestures.status.select_slot");
            color = COLOR_WARN;
        } else if (isStale(selectedSlot)) {
            text = Component.translatable("gui.runic_gestures.stale");
            color = COLOR_WARN;
        } else {
            text = Component.translatable("gui.runic_gestures.hint_stroke");
            color = COLOR_TEXT_DIM;
        }
        guiGraphics.drawString(this.font, text, this.leftPos + STATUS_X, this.topPos + STATUS_Y, color, false);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, 8, 6, COLOR_TEXT, false);
        guiGraphics.drawString(this.font, Component.translatable("gui.runic_gestures.spellbook"),
                40, 20, COLOR_TEXT_DIM, false);
        guiGraphics.drawString(this.font, Component.translatable("container.inventory"),
                8, this.imageHeight - 94, COLOR_TEXT, false);
    }

    // --------------------------------------------------------------- input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (inside(mouseX, mouseY, SAVE_X, BUTTON_Y, BUTTON_W, BUTTON_H)) {
                saveDraft();
                return true;
            }
            if (inside(mouseX, mouseY, CLEAR_X, BUTTON_Y, BUTTON_W, BUTTON_H)) {
                clearDraft();
                return true;
            }
            int slot = spellSlotAt(mouseX, mouseY);
            if (slot >= 0) {
                selectSlot(slot);
                return true;
            }
            if (insideCanvas(mouseX, mouseY)) {
                if (selectedSlot < 0) {
                    setStatus("select_slot", COLOR_WARN);
                    return true;
                }
                drawing = true;
                hasDraft = true;
                draft.clear();
                addDraftPoint(mouseX, mouseY);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (drawing && button == 0) {
            addDraftPoint(mouseX, mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (drawing && button == 0) {
            drawing = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void selectSlot(int slotIndex) {
        if (slotIndex == selectedSlot) {
            return;
        }
        selectedSlot = slotIndex;
        draft.clear();
        hasDraft = false;
        drawing = false;
        status = Component.empty();
    }

    private void clearDraft() {
        if (selectedSlot < 0) {
            setStatus("select_slot", COLOR_WARN);
            return;
        }
        draft.clear();
        hasDraft = true;
        drawing = false;
        setStatus("empty_draft", COLOR_TEXT_DIM);
    }

    private void saveDraft() {
        if (selectedSlot < 0) {
            setStatus("select_slot", COLOR_WARN);
            return;
        }
        if (!hasDraft) {
            setStatus("draw_first", COLOR_WARN);
            return;
        }

        List<Point2> sampled;
        if (draft.isEmpty()) {
            sampled = List.of();
        } else {
            if (GestureProcessing.pathLength(draft) < MIN_DRAFT_LENGTH) {
                setStatus("too_short", COLOR_WARN);
                return;
            }
            sampled = GestureProcessing.resample(draft, GestureProcessing.RESAMPLE_POINTS);
        }

        float angle = sampled.isEmpty() ? 0.0f : GestureProcessing.indicativeAngle(sampled);
        PacketDistributor.sendToServer(new SaveGesturePacket(
                this.menu.containerId, selectedSlot, sampled, angle));

        if (sampled.isEmpty()) {
            setStatus("deleted", COLOR_GOOD);
        } else {
            setStatus("saved", COLOR_GOOD);
        }
        draft.clear();
        hasDraft = false;
        drawing = false;
    }

    private void addDraftPoint(double mouseX, double mouseY) {
        if (draft.size() >= MAX_DRAFT_POINTS) {
            return;
        }
        int canvasLeft = this.leftPos + CANVAS_X;
        int canvasTop = this.topPos + CANVAS_Y;
        double nx = ((mouseX - canvasLeft) / (CANVAS_SIZE - 1.0)) * 2.0 - 1.0;
        double ny = 1.0 - ((mouseY - canvasTop) / (CANVAS_SIZE - 1.0)) * 2.0;
        Point2 point = new Point2(
                (float) Math.max(-1.0, Math.min(1.0, nx)),
                (float) Math.max(-1.0, Math.min(1.0, ny)));

        if (!draft.isEmpty()) {
            Point2 last = draft.get(draft.size() - 1);
            double dx = point.x() - last.x();
            double dy = point.y() - last.y();
            if (dx * dx + dy * dy < MIN_POINT_DISTANCE_SQR) {
                return;
            }
        }
        draft.add(point);
    }

    private void setStatus(String key, int color) {
        this.status = Component.translatable("gui.runic_gestures.status." + key);
        this.statusColor = color;
    }

    // ---------------------------------------------------------- hit-testing

    private boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        double relX = mouseX - this.leftPos;
        double relY = mouseY - this.topPos;
        return relX >= x && relX < x + width && relY >= y && relY < y + height;
    }

    private boolean insideCanvas(double mouseX, double mouseY) {
        return inside(mouseX, mouseY, CANVAS_X, CANVAS_Y, CANVAS_SIZE, CANVAS_SIZE);
    }

    private int spellSlotAt(double mouseX, double mouseY) {
        List<SpellSlot> spells = spells();
        for (int i = 0; i < spells.size() && i < SPELL_COLS * SPELL_ROWS; i++) {
            if (inside(mouseX, mouseY, cellX(i), cellY(i), 16, 16)) {
                return spells.get(i).index();
            }
        }
        return -1;
    }

    private SpellSlot hoveredSpell(int mouseX, int mouseY) {
        List<SpellSlot> spells = spells();
        for (int i = 0; i < spells.size() && i < SPELL_COLS * SPELL_ROWS; i++) {
            if (inside(mouseX, mouseY, cellX(i), cellY(i), 16, 16)) {
                return spells.get(i);
            }
        }
        return null;
    }

    private static int cellX(int index) {
        return SPELL_LIST_X + (index % SPELL_COLS) * SPELL_CELL;
    }

    private static int cellY(int index) {
        return SPELL_LIST_Y + (index / SPELL_COLS) * SPELL_CELL;
    }

    // -------------------------------------------------------------- drawing

    private void drawPolyline(GuiGraphics guiGraphics, List<Point2> points, int color) {
        if (points.isEmpty()) {
            return;
        }
        int lastX = screenX(points.get(0));
        int lastY = screenY(points.get(0));
        for (int i = 1; i < points.size(); i++) {
            int x = screenX(points.get(i));
            int y = screenY(points.get(i));
            drawLine(guiGraphics, lastX, lastY, x, y, color);
            lastX = x;
            lastY = y;
        }
    }

    private void drawLine(GuiGraphics guiGraphics, int x0, int y0, int x1, int y1, int color) {
        int dx = x1 - x0;
        int dy = y1 - y0;
        int steps = Math.max(Math.abs(dx), Math.abs(dy));
        if (steps == 0) {
            guiGraphics.fill(x0, y0, x0 + 2, y0 + 2, color);
            return;
        }
        for (int i = 0; i <= steps; i++) {
            int x = x0 + Math.round((float) dx * i / steps);
            int y = y0 + Math.round((float) dy * i / steps);
            guiGraphics.fill(x, y, x + 2, y + 2, color);
        }
    }

    private void drawStartArrow(GuiGraphics guiGraphics, Point2 start, Point2 next, int color) {
        int sx = screenX(start);
        int sy = screenY(start);
        int nx = screenX(next);
        int ny = screenY(next);
        double dx = sx - nx;
        double dy = sy - ny;
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length < 1.0e-4) {
            return;
        }
        dx /= length;
        dy /= length;
        int tailX = (int) Math.round(sx + dx * 10.0);
        int tailY = (int) Math.round(sy + dy * 10.0);
        drawLine(guiGraphics, sx, sy, tailX, tailY, color);

        double wing = 0.55;
        double cos = Math.cos(wing);
        double sin = Math.sin(wing);
        int wingX1 = (int) Math.round(tailX + (dx * cos - dy * sin) * 5.0);
        int wingY1 = (int) Math.round(tailY + (dx * sin + dy * cos) * 5.0);
        int wingX2 = (int) Math.round(tailX + (dx * cos + dy * sin) * 5.0);
        int wingY2 = (int) Math.round(tailY + (-dx * sin + dy * cos) * 5.0);
        drawLine(guiGraphics, tailX, tailY, wingX1, wingY1, color);
        drawLine(guiGraphics, tailX, tailY, wingX2, wingY2, color);
    }

    private void drawEndDot(GuiGraphics guiGraphics, Point2 end, int color) {
        int x = screenX(end);
        int y = screenY(end);
        guiGraphics.fill(x - 2, y - 2, x + 2, y + 2, color);
        guiGraphics.fill(x - 1, y - 1, x + 1, y + 1, 0xFFFFFFFF);
    }

    private int screenX(Point2 point) {
        float clamped = Math.max(-1.0f, Math.min(1.0f, point.x()));
        return this.leftPos + CANVAS_X + Math.round((clamped + 1.0f) * 0.5f * (CANVAS_SIZE - 1));
    }

    private int screenY(Point2 point) {
        float clamped = Math.max(-1.0f, Math.min(1.0f, point.y()));
        return this.topPos + CANVAS_Y + Math.round((1.0f - clamped) * 0.5f * (CANVAS_SIZE - 1));
    }

    private void drawSlotFrame(GuiGraphics guiGraphics, int x, int y, int borderColor) {
        guiGraphics.fill(x, y, x + 18, y + 18, COLOR_SLOT_BG);
        guiGraphics.fill(x, y, x + 18, y + 1, borderColor);
        guiGraphics.fill(x, y + 17, x + 18, y + 18, borderColor);
        guiGraphics.fill(x, y, x + 1, y + 18, borderColor);
        guiGraphics.fill(x + 17, y, x + 18, y + 18, borderColor);
    }
}