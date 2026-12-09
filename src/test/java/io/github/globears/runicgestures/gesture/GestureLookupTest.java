package io.github.globears.runicgestures.gesture;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GestureLookupTest {

    private static GestureTemplate template(int slot, String spellId) {
        return new GestureTemplate(slot, spellId, 0.0f,
                List.of(new Point2(0.0f, 0.0f), new Point2(1.0f, 0.0f)));
    }

    @Test
    void resolvesSlotWithMatchingSpellAndTemplate() {
        Map<Integer, String> spells = Map.of(0, "fireball", 2, "frost_bolt");
        List<GestureTemplate> templates = List.of(template(0, "fireball"), template(2, "frost_bolt"));

        assertEquals(2, GestureLookup.findSlotForSpell(spells, templates, "frost_bolt"));
        assertEquals(0, GestureLookup.findSlotForSpell(spells, templates, "fireball"));
    }

    @Test
    void ignoresSlotWithoutTemplate() {
        Map<Integer, String> spells = Map.of(0, "fireball");

        assertEquals(-1, GestureLookup.findSlotForSpell(spells, List.of(), "fireball"));
        assertEquals(-1, GestureLookup.findSlotForSpell(spells, List.of(template(1, "fireball")), "fireball"));
    }

    @Test
    void ignoresStaleTemplate() {
        Map<Integer, String> spells = Map.of(0, "frost_bolt");
        List<GestureTemplate> templates = List.of(template(0, "fireball"));

        assertEquals(-1, GestureLookup.findSlotForSpell(spells, templates, "fireball"));
        assertEquals(-1, GestureLookup.findSlotForSpell(spells, templates, "frost_bolt"));
    }

    @Test
    void duplicateSpellResolvesToLowestSlot() {
        Map<Integer, String> spells = Map.of(3, "fireball", 1, "fireball");
        List<GestureTemplate> templates = List.of(template(3, "fireball"), template(1, "fireball"));

        assertEquals(1, GestureLookup.findSlotForSpell(spells, templates, "fireball"));
    }

    @Test
    void unresolvableInputsReturnMinusOne() {
        Map<Integer, String> spells = Map.of(0, "fireball");
        List<GestureTemplate> templates = List.of(template(0, "fireball"));

        assertEquals(-1, GestureLookup.findSlotForSpell(spells, templates, null));
        assertEquals(-1, GestureLookup.findSlotForSpell(Map.of(), templates, "fireball"));
        assertEquals(-1, GestureLookup.findSlotForSpell(spells, templates, "unknown_spell"));
    }
}