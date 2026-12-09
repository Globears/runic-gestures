package io.github.globears.runicgestures.gesture;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CastSwitchPolicyTest {

    @Test
    void idleStartsTheSpell() {
        assertEquals(CastSwitchPolicy.Action.CAST,
                CastSwitchPolicy.decide(false, "", "fireball"));
        assertEquals(CastSwitchPolicy.Action.CAST,
                CastSwitchPolicy.decide(false, "frost_bolt", "fireball"));
    }

    @Test
    void sameSpellIsInterruptedOnly() {
        assertEquals(CastSwitchPolicy.Action.INTERRUPT,
                CastSwitchPolicy.decide(true, "fireball", "fireball"));
    }

    @Test
    void differentSpellSwitches() {
        assertEquals(CastSwitchPolicy.Action.SWITCH,
                CastSwitchPolicy.decide(true, "frost_bolt", "fireball"));
    }

    @Test
    void missingCastingSpellIdSwitchesInsteadOfInterrupting() {
        assertEquals(CastSwitchPolicy.Action.SWITCH,
                CastSwitchPolicy.decide(true, null, "fireball"));
        assertEquals(CastSwitchPolicy.Action.SWITCH,
                CastSwitchPolicy.decide(true, "", "fireball"));
    }
}