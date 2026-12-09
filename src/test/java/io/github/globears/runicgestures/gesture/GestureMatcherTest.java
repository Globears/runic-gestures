package io.github.globears.runicgestures.gesture;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GestureMatcherTest {
    private static final GestureMatcher.Settings SETTINGS = GestureMatcher.Settings.DEFAULT;

    private static List<Point2> drawnLine() {
        return GestureTestShapes.line(-1.0f, 0.0f, 1.0f, 0.0f, 30);
    }

    private static List<Point2> drawnCircle() {
        return GestureTestShapes.circle(1.0f, 60);
    }

    @Test
    void uniqueBestMatchSucceeds() {
        List<GestureTemplate> templates = List.of(
                GestureTemplate.create(0, "fireball", drawnLine()),
                GestureTemplate.create(3, "frost_bolt", drawnCircle())
        );
        Map<Integer, String> currentSpells = Map.of(0, "fireball", 3, "frost_bolt");

        // Same line, translated and scaled.
        GestureMatcher.Result result = GestureMatcher.match(
                GestureTestShapes.transform(drawnLine(), 3.0f, 5.0f, -2.0f),
                templates, currentSpells, SETTINGS);

        assertTrue(result instanceof GestureMatcher.Success, "expected success but got " + result);
        GestureMatcher.Success success = (GestureMatcher.Success) result;
        assertEquals(0, success.slotIndex());
        assertTrue(success.score() > 0.99);
        assertEquals(2, success.scores().size());
    }

    @Test
    void tiesAreAmbiguous() {
        List<GestureTemplate> templates = List.of(
                GestureTemplate.create(0, "fireball", drawnLine()),
                GestureTemplate.create(1, "spark", drawnLine())
        );
        Map<Integer, String> currentSpells = Map.of(0, "fireball", 1, "spark");

        GestureMatcher.Result result = GestureMatcher.match(drawnLine(), templates, currentSpells, SETTINGS);

        assertTrue(result instanceof GestureMatcher.Failure, "expected ambiguous failure, got " + result);
        assertEquals(GestureMatcher.FailureReason.AMBIGUOUS, ((GestureMatcher.Failure) result).reason());
    }

    @Test
    void belowThresholdIsNoMatch() {
        List<GestureTemplate> templates = List.of(
                GestureTemplate.create(0, "fireball", drawnLine())
        );
        Map<Integer, String> currentSpells = Map.of(0, "fireball");

        GestureMatcher.Result result = GestureMatcher.match(drawnCircle(), templates, currentSpells, SETTINGS);

        assertTrue(result instanceof GestureMatcher.Failure, "expected no-match failure, got " + result);
        assertEquals(GestureMatcher.FailureReason.NO_MATCH, ((GestureMatcher.Failure) result).reason());
    }

    @Test
    void rotatedStrokeIsRejectedByDirectionGateEvenThoughShapeMatches() {
        List<GestureTemplate> templates = List.of(
                GestureTemplate.create(0, "fireball", GestureTestShapes.zigzag())
        );
        Map<Integer, String> currentSpells = Map.of(0, "fireball");

        List<Point2> rotated = GestureTestShapes.rotate(GestureTestShapes.zigzag(), 45.0);
        GestureMatcher.Result result = GestureMatcher.match(rotated, templates, currentSpells, SETTINGS);

        assertTrue(result instanceof GestureMatcher.Failure, "gate should reject rotated stroke, got " + result);
        assertEquals(GestureMatcher.FailureReason.NO_MATCH, ((GestureMatcher.Failure) result).reason());
        assertEquals(0.0, ((GestureMatcher.Failure) result).scores().get(0), 1.0e-9);
    }

    @Test
    void staleTemplatesAreExcluded() {
        List<GestureTemplate> templates = List.of(
                GestureTemplate.create(0, "old_spell", drawnLine())
        );
        Map<Integer, String> currentSpells = Map.of(0, "new_spell");

        GestureMatcher.Result result = GestureMatcher.match(drawnLine(), templates, currentSpells, SETTINGS);

        assertTrue(result instanceof GestureMatcher.Failure);
        assertEquals(GestureMatcher.FailureReason.NO_GESTURES, ((GestureMatcher.Failure) result).reason());
        assertTrue(((GestureMatcher.Failure) result).scores().isEmpty());
    }

    @Test
    void emptySlotIsExcluded() {
        List<GestureTemplate> templates = List.of(
                GestureTemplate.create(0, "fireball", drawnLine())
        );
        // Slot 0 currently has no spell.
        GestureMatcher.Result result = GestureMatcher.match(drawnLine(), templates, Map.of(), SETTINGS);

        assertTrue(result instanceof GestureMatcher.Failure);
        assertEquals(GestureMatcher.FailureReason.NO_GESTURES, ((GestureMatcher.Failure) result).reason());
    }

    @Test
    void noTemplatesIsNoGestures() {
        GestureMatcher.Result result = GestureMatcher.match(drawnLine(), List.of(), Map.of(), SETTINGS);

        assertTrue(result instanceof GestureMatcher.Failure);
        assertEquals(GestureMatcher.FailureReason.NO_GESTURES, ((GestureMatcher.Failure) result).reason());
    }

    @Test
    void closeSecondPlaceIsAmbiguous() {
        // Both slots draw lines, but one is bent slightly so the scores are close yet not tied.
        List<Point2> bent = new java.util.ArrayList<>(drawnLine());
        bent.set(bent.size() / 2, new Point2(0.0f, 0.02f));

        List<GestureTemplate> templates = List.of(
                GestureTemplate.create(0, "fireball", drawnLine()),
                GestureTemplate.create(1, "spark", bent)
        );
        Map<Integer, String> currentSpells = Map.of(0, "fireball", 1, "spark");

        GestureMatcher.Result result = GestureMatcher.match(drawnLine(), templates, currentSpells, SETTINGS);

        assertTrue(result instanceof GestureMatcher.Failure, "expected ambiguous failure, got " + result);
        assertEquals(GestureMatcher.FailureReason.AMBIGUOUS, ((GestureMatcher.Failure) result).reason());
    }
}