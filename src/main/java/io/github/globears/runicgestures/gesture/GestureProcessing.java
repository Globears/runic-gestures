package io.github.globears.runicgestures.gesture;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pure (Minecraft-independent) $1 unistroke helpers.
 *
 * <p>Algorithm basis: the "$1 Recognizer" as described by Wobbrock, Wilson and Li (UIST 2007).
 * This is an independent implementation with an important deliberate change: both shapes are
 * scaled uniformly by {@code max(width, height)} rather than stretched to a square, so wide and
 * narrow arcs stay distinguishable. Rotation search is not performed; instead the indicative
 * angle is used both to normalize rotation and as a direction gate (see {@link GestureMatcher}).
 */
public final class GestureProcessing {
    /** Number of points every stroke is resampled to. */
    public static final int RESAMPLE_POINTS = 64;

    /**
     * Standard $1 score denominator. With shapes normalized so their longest side is 1.0,
     * an average point distance of this value scores 0 and identical shapes score 1.
     */
    private static final double SCORE_MAX_AVERAGE_DISTANCE = 0.5;

    private static final double EPSILON = 1.0e-6;

    private GestureProcessing() {
    }

    /**
     * A stroke after resampling and normalization.
     *
     * @param resampled        exactly {@link #RESAMPLE_POINTS} points (fewer only for empty input)
     * @param normalized       rotation/scale/translation-normalized version of {@code resampled}
     * @param indicativeAngle  angle in degrees from the centroid to the first point
     */
    public record ProcessedGesture(List<Point2> resampled, List<Point2> normalized, float indicativeAngle) {
        public ProcessedGesture {
            resampled = List.copyOf(resampled);
            normalized = List.copyOf(normalized);
        }
    }

    public static ProcessedGesture process(List<Point2> rawPoints) {
        List<Point2> resampled = resample(rawPoints, RESAMPLE_POINTS);
        return new ProcessedGesture(resampled, normalize(resampled), indicativeAngle(resampled));
    }

    /**
     * Resamples a polyline to {@code count} points spaced evenly by path length.
     * Degenerate input (empty, single point, all points identical) is returned as repeated copies
     * of the first point instead of throwing.
     */
    public static List<Point2> resample(List<Point2> points, int count) {
        if (count <= 0 || points == null || points.isEmpty()) {
            return List.of();
        }
        if (count == 1) {
            return List.of(points.get(0));
        }

        double totalLength = pathLength(points);
        if (points.size() == 1 || totalLength < EPSILON) {
            return Collections.nCopies(count, points.get(0));
        }

        double[] cumulative = new double[points.size()];
        for (int i = 1; i < points.size(); i++) {
            cumulative[i] = cumulative[i - 1] + distance(points.get(i - 1), points.get(i));
        }

        double interval = totalLength / (count - 1);
        List<Point2> result = new ArrayList<>(count);
        result.add(points.get(0));

        double target = interval;
        int i = 1;
        while (i < points.size() && result.size() < count) {
            double segmentLength = distance(points.get(i - 1), points.get(i));
            if (segmentLength < EPSILON) {
                i++;
                continue;
            }
            if (cumulative[i] >= target) {
                double t = (target - cumulative[i - 1]) / segmentLength;
                result.add(lerp(points.get(i - 1), points.get(i), t));
                target += interval;
            } else {
                i++;
            }
        }

        while (result.size() < count) {
            result.add(points.get(points.size() - 1));
        }
        return result;
    }

    public static double pathLength(List<Point2> points) {
        double length = 0.0;
        for (int i = 1; i < points.size(); i++) {
            length += distance(points.get(i - 1), points.get(i));
        }
        return length;
    }

    public static Point2 centroid(List<Point2> points) {
        if (points.isEmpty()) {
            return new Point2(0.0f, 0.0f);
        }
        double x = 0.0;
        double y = 0.0;
        for (Point2 point : points) {
            x += point.x();
            y += point.y();
        }
        return new Point2((float) (x / points.size()), (float) (y / points.size()));
    }

    /**
     * Angle in degrees from the centroid to the first point (canvas: x right, y up).
     */
    public static float indicativeAngle(List<Point2> points) {
        if (points.isEmpty()) {
            return 0.0f;
        }
        Point2 centroid = centroid(points);
        Point2 first = points.get(0);
        return (float) Math.toDegrees(Math.atan2(first.y() - centroid.y(), first.x() - centroid.x()));
    }

    /**
     * Rotation-normalizes (about the centroid by {@code -indicativeAngle}), uniformly scales so the
     * longer bounding-box side is 1.0, and translates the centroid to the origin.
     * Degenerate input collapses to zeroes rather than producing NaNs.
     */
    public static List<Point2> normalize(List<Point2> points) {
        if (points.isEmpty()) {
            return List.of();
        }

        Point2 centroid = centroid(points);
        double theta = Math.toRadians(indicativeAngle(points));
        double cos = Math.cos(theta);
        double sin = Math.sin(theta);

        double minX = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        double[] rotatedX = new double[points.size()];
        double[] rotatedY = new double[points.size()];

        for (int i = 0; i < points.size(); i++) {
            double dx = points.get(i).x() - centroid.x();
            double dy = points.get(i).y() - centroid.y();
            // Rotate by -theta around the centroid.
            double rx = dx * cos + dy * sin;
            double ry = -dx * sin + dy * cos;
            rotatedX[i] = rx;
            rotatedY[i] = ry;
            minX = Math.min(minX, rx);
            maxX = Math.max(maxX, rx);
            minY = Math.min(minY, ry);
            maxY = Math.max(maxY, ry);
        }

        double scale = Math.max(maxX - minX, maxY - minY);
        List<Point2> result = new ArrayList<>(points.size());
        if (scale < EPSILON) {
            for (int i = 0; i < points.size(); i++) {
                result.add(new Point2(0.0f, 0.0f));
            }
            return result;
        }

        for (int i = 0; i < points.size(); i++) {
            result.add(new Point2((float) (rotatedX[i] / scale), (float) (rotatedY[i] / scale)));
        }
        return result;
    }

    /**
     * Standard $1 score for two normalized strokes of equal length: {@code 1 - averageDistance / 0.5},
     * clamped to {@code [0, 1]}. Returns 0 for empty or mismatched strokes.
     */
    public static double score(List<Point2> normalizedTemplate, List<Point2> normalizedCandidate) {
        if (normalizedTemplate.isEmpty()
                || normalizedCandidate.isEmpty()
                || normalizedTemplate.size() != normalizedCandidate.size()) {
            return 0.0;
        }

        double sum = 0.0;
        for (int i = 0; i < normalizedTemplate.size(); i++) {
            sum += distance(normalizedTemplate.get(i), normalizedCandidate.get(i));
        }
        double averageDistance = sum / normalizedTemplate.size();
        return Math.max(0.0, Math.min(1.0, 1.0 - averageDistance / SCORE_MAX_AVERAGE_DISTANCE));
    }

    /**
     * Absolute angular difference in degrees in {@code [0, 180]}, wrapping across ±180°.
     */
    public static double angleDifference(double angleA, double angleB) {
        return Math.abs(Math.IEEEremainder(angleA - angleB, 360.0));
    }

    public static boolean passesDirectionGate(double candidateAngle, double templateAngle, double gateDegrees) {
        return angleDifference(candidateAngle, templateAngle) <= gateDegrees;
    }

    private static double distance(Point2 a, Point2 b) {
        double dx = a.x() - b.x();
        double dy = a.y() - b.y();
        return Math.sqrt(dx * dx + dy * dy);
    }

    private static Point2 lerp(Point2 a, Point2 b, double t) {
        return new Point2(
                (float) (a.x() + (b.x() - a.x()) * t),
                (float) (a.y() + (b.y() - a.y()) * t)
        );
    }
}