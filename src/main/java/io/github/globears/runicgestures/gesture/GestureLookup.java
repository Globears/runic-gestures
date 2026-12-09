package io.github.globears.runicgestures.gesture;

import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Resolves a spell id to a spellbook slot that can be cast with a gesture.
 *
 * <p>Used by the "tap" shortcut (a stroke too short to be a shape): the tap repeats the spell
 * that is currently being cast or the last spell the player cast with a gesture. Resolution goes
 * through the equipped spellbook's current slot contents rather than a remembered slot index, so
 * swapping spellbooks or moving spells between slots cannot select the wrong spell.
 *
 * <p>Pure logic (no Minecraft types) so it can be unit tested.
 */
public final class GestureLookup {

    /**
     * @param spellIdsBySlot current spell id for every non-empty slot of the equipped spellbook
     * @param templates      gesture templates stored on that spellbook
     * @param spellId        spell to resolve; may be null
     * @return the lowest slot index whose current spell is {@code spellId} and which has a matching
     *         gesture template, or {@code -1} when the spell cannot be cast with a gesture
     */
    public static int findSlotForSpell(Map<Integer, String> spellIdsBySlot,
                                       List<GestureTemplate> templates,
                                       String spellId) {
        if (spellId == null || spellIdsBySlot.isEmpty() || templates.isEmpty()) {
            return -1;
        }

        // Iterate in a deterministic order so duplicate spells always resolve to the same slot.
        for (int slot : new TreeSet<>(spellIdsBySlot.keySet())) {
            if (!spellId.equals(spellIdsBySlot.get(slot))) {
                continue;
            }
            for (GestureTemplate template : templates) {
                if (template.slotIndex() == slot && spellId.equals(template.spellId())) {
                    return slot;
                }
            }
        }
        return -1;
    }

    private GestureLookup() {
    }
}