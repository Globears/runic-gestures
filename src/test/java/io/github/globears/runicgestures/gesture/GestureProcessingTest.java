package io.github.globears.runicgestures.gesture;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GestureProcessingTest {
    private static final double EPSILON = 1.0e-4;

    @Test
    void resampleProducesFixedCountAndKeepsEndpoints() {
        List<Point2> raw = GestureTestShapes.line(0.0f, 0.0f, 10.0f, 0.0f, 5);
        List<Point2> sampled = GestureProcessing.resample(raw, GestureProcessing.RESAMPLE_POINTS);

        assertEquals(GestureProcessing.RESAMPLE_POINTS, sampled.size());
        assertEquals(0.0f, sampled.get(0).x(), EPSILON);
        assertEquals(0.0f, sampled.get(0).y(), EPSILON);
        assertEquals(10.0f, sampled.get(sampled.size() - 1).x(), EPSILON);
        assertEquals(0.0f, sampled.get(sampled.size() - 1).y(), EPSILON);

        // Uniform spacing along a straight line.
        for (int i = 1; i < sampled.size(); i++) {
            assertEquals(sampled.get(1).x() - sampled.get(0).x(),
                    sampled.get(i).x() - sampled.get(i - 1).x(), EPSILON);
        }
    }

    @Test
    void resampleHandlesDegenerateInput() {
        assertEquals(List.of(), GestureProcessing.resample(List.of(), 64));
        assertEquals(List.of(), GestureProcessing.resample(List.of(new Point2(1.0f, 2.0f)), 0));

        List<Point2> single = GestureProcessing.resample(List.of(new Point2(1.0f, 2.0f)), 64);
        assertEquals(64, single.size());
        assertTrue(single.stream().allMatch(point -> point.x() == 1.0f && point.y() == 2.0f));

        List<Point2> repeated = new ArrayList<>(Collections.nCopies(10, new Point2(3.0f, 4.0f)));
        List<Point2> resampledRepeated = GestureProcessing.resample(repeated, 64);
        assertEquals(64, resampledRepeated.size());
        assertTrue(resampledRepeated.stream().allMatch(point -> point.x() == 3.0f && point.y() == 4.0f));
    }

    @Test
    void translationAndUniformScaleScoreHigh() {
        List<Point2> base = GestureTestShapes.zigzag();
        List<Point2> moved = GestureTestShapes.transform(base, 2.5f, 7.0f, -3.0f);

        double score = GestureProcessing.score(
                GestureProcessing.process(base).normalized(),
                GestureProcessing.process(moved).normalized());

        assertTrue(score > 0.99, "uniform scale + translation should normalize away, got " + score);
    }

    @Test
    void rotationKeepsShapeButFailsDirectionGate() {
        List<Point2> base = GestureTestShapes.zigzag();
        List<Point2> rotated = GestureTestShapes.rotate(base, 45.0);

        GestureProcessing.ProcessedGesture baseGesture = GestureProcessing.process(base);
        GestureProcessing.ProcessedGesture rotatedGesture = GestureProcessing.process(rotated);

        double shapeScore = GestureProcessing.score(baseGesture.normalized(), rotatedGesture.normalized());
        assertTrue(shapeScore > 0.9, "rotation-normalized shapes should still match, got " + shapeScore);
        assertEquals(45.0, GestureProcessing.angleDifference(
                rotatedGesture.indicativeAngle(), baseGesture.indicativeAngle()), 1.0);
        assertFalse(GestureProcessing.passesDirectionGate(
                rotatedGesture.indicativeAngle(), baseGesture.indicativeAngle(), 30.0));
    }

    @Test
    void reversedStrokeFailsDirectionGate() {
        List<Point2> base = GestureTestShapes.zigzag();
        List<Point2> reversed = GestureTestShapes.reversed(base);

        GestureProcessing.ProcessedGesture baseGesture = GestureProcessing.process(base);
        GestureProcessing.ProcessedGesture reversedGesture = GestureProcessing.process(reversed);

        assertFalse(GestureProcessing.passesDirectionGate(
                reversedGesture.indicativeAngle(), baseGesture.indicativeAngle(), 30.0));
    }

    @Test
    void differentShapesScoreBelowThreshold() {
        List<Point2> line = GestureTestShapes.line(-1.0f, 0.0f, 1.0f, 0.0f, 40);
        List<Point2> circle = GestureTestShapes.circle(1.0f, 80);

        double score = GestureProcessing.score(
                GestureProcessing.process(line).normalized(),
                GestureProcessing.process(circle).normalized());

        assertTrue(score < 0.75, "line and circle should not match, got " + score);
    }

    @Test
    void degenerateStrokesDoNotCrash() {
        GestureProcessing.ProcessedGesture empty = assertDoesNotThrow(() -> GestureProcessing.process(List.of()));
        assertTrue(empty.resampled().isEmpty());
        assertTrue(empty.normalized().isEmpty());

        List<List<Point2>> degenerate = List.of(
                List.of(new Point2(0.0f, 0.0f)),
                Collections.nCopies(8, new Point2(1.0f, 1.0f)),
                GestureTestShapes.line(0.0f, 0.0f, 0.0f, 0.0f, 2)
        );

        for (List<Point2> input : degenerate) {
            assertDoesNotThrow(() -> {
                GestureProcessing.ProcessedGesture gesture = GestureProcessing.process(input);
                assertEquals(GestureProcessing.RESAMPLE_POINTS, gesture.resampled().size());
                assertEquals(GestureProcessing.RESAMPLE_POINTS, gesture.normalized().size());
                assertTrue(gesture.normalized().stream().allMatch(point ->
                        Float.isFinite(point.x()) && Float.isFinite(point.y())));
            });
        }
    }
}