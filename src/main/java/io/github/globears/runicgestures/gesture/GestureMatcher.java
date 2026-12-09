package io.github.globears.runicgestures.gesture;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Matches one drawn stroke against the gesture templates stored on a spellbook.
 *
 * <p>Only templates whose recorded spell id still matches the slot's current spell participate;
 * stale templates are silently ignored. The best score must clear the absolute threshold and lead
 * the runner-up by the configured margin, otherwise the cast is rejected.
 */
public final class GestureMatcher {

    public record Settings(double scoreThreshold, double scoreMargin, double directionGateDegrees) {
        public static final Settings DEFAULT = new Settings(0.75, 0.08, 30.0);

        public Settings {
            if (scoreThreshold < 0.0 || scoreThreshold > 1.0) {
                throw new IllegalArgumentException("scoreThreshold must be in [0, 1]: " + scoreThreshold);
            }
            if (scoreMargin < 0.0 || scoreMargin > 1.0) {
                throw new IllegalArgumentException("scoreMargin must be in [0, 1]: " + scoreMargin);
            }
            if (directionGateDegrees < 0.0 || directionGateDegrees > 180.0) {
                throw new IllegalArgumentException("directionGateDegrees must be in [0, 180]: " + directionGateDegrees);
            }
        }
    }

    public enum FailureReason {
        /** No template exists for any slot that currently holds a matching spell. */
        NO_GESTURES,
        /** The best eligible score is below the threshold. */
        NO_MATCH,
        /** The best score does not lead the second best by the required margin. */
        AMBIGUOUS
    }

    public sealed interface Result permits Success, Failure {
        /** Score for every eligible slot, for debug output and UI. */
        Map<Integer, Double> scores();
    }

    public record Success(int slotIndex, double score, double secondBestScore,
                          Map<Integer, Double> scores) implements Result {
        public Success {
            scores = Map.copyOf(scores);
        }
    }

    public record Failure(FailureReason reason, double bestScore, double secondBestScore,
                          Map<Integer, Double> scores) implements Result {
        public Failure {
            scores = Map.copyOf(scores);
        }
    }

    private GestureMatcher() {
    }

    /**
     * @param rawPoints              the candidate stroke in canvas coordinates (any length)
     * @param templates              gesture templates from the equipped spellbook
     * @param currentSpellIdsBySlot  spell id currently occupying each slot; slots absent from the map
     *                               (empty slots or no spell container) never match
     */
    public static Result match(List<Point2> rawPoints,
                               List<GestureTemplate> templates,
                               Map<Integer, String> currentSpellIdsBySlot,
                               Settings settings) {
        GestureProcessing.ProcessedGesture candidate = GestureProcessing.process(rawPoints);
        Map<Integer, Double> scores = new TreeMap<>();

        for (GestureTemplate template : templates) {
            String currentSpellId = currentSpellIdsBySlot.get(template.slotIndex());
            if (currentSpellId == null || !currentSpellId.equals(template.spellId())) {
                continue;
            }

            double score = 0.0;
            if (GestureProcessing.passesDirectionGate(
                    candidate.indicativeAngle(), template.indicativeAngle(), settings.directionGateDegrees())) {
                GestureProcessing.ProcessedGesture templateShape = GestureProcessing.process(template.points());
                score = GestureProcessing.score(templateShape.normalized(), candidate.normalized());
            }
            scores.merge(template.slotIndex(), score, Math::max);
        }

        if (scores.isEmpty()) {
            return new Failure(FailureReason.NO_GESTURES, 0.0, 0.0, scores);
        }

        int bestSlot = -1;
        double best = Double.NEGATIVE_INFINITY;
        double second = Double.NEGATIVE_INFINITY;
        for (Map.Entry<Integer, Double> entry : scores.entrySet()) {
            double score = entry.getValue();
            if (score > best) {
                second = best;
                best = score;
                bestSlot = entry.getKey();
            } else if (score > second) {
                second = score;
            }
        }

        double secondBest = scores.size() > 1 ? second : 0.0;
        if (best < settings.scoreThreshold()) {
            return new Failure(FailureReason.NO_MATCH, best, secondBest, scores);
        }
        if (scores.size() > 1 && best - secondBest < settings.scoreMargin()) {
            return new Failure(FailureReason.AMBIGUOUS, best, secondBest, scores);
        }
        return new Success(bestSlot, best, secondBest, scores);
    }
}