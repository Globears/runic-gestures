package io.github.globears.runicgestures.gesture;

import java.util.ArrayList;
import java.util.List;

/**
 * Deterministic synthetic strokes shared by the gesture tests.
 */
final class GestureTestShapes {
    private GestureTestShapes() {
    }

    /** Straight line sampled at {@code steps + 1} points. */
    static List<Point2> line(float x1, float y1, float x2, float y2, int steps) {
        List<Point2> points = new ArrayList<>(steps + 1);
        for (int i = 0; i <= steps; i++) {
            float t = (float) i / steps;
            points.add(new Point2(x1 + (x2 - x1) * t, y1 + (y2 - y1) * t));
        }
        return points;
    }

    /** Asymmetric zig-zag: start at the lower-left, end at the upper-right. */
    static List<Point2> zigzag() {
        return List.of(
                new Point2(-1.0f, -1.0f),
                new Point2(-1.0f, 1.0f),
                new Point2(-0.2f, 0.1f),
                new Point2(0.6f, -0.8f),
                new Point2(1.0f, 1.0f)
        );
    }

    /** Clockwise circle (canvas y-up) starting at the leftmost point. */
    static List<Point2> circle(float radius, int steps) {
        List<Point2> points = new ArrayList<>(steps + 1);
        for (int i = 0; i <= steps; i++) {
            double degrees = 180.0 + 360.0 * i / steps;
            double radians = Math.toRadians(degrees);
            points.add(new Point2((float) (radius * Math.cos(radians)), (float) (radius * Math.sin(radians))));
        }
        return points;
    }

    static List<Point2> transform(List<Point2> points, float scale, float offsetX, float offsetY) {
        List<Point2> result = new ArrayList<>(points.size());
        for (Point2 point : points) {
            result.add(new Point2(point.x() * scale + offsetX, point.y() * scale + offsetY));
        }
        return result;
    }

    static List<Point2> rotate(List<Point2> points, double degrees) {
        double radians = Math.toRadians(degrees);
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        List<Point2> result = new ArrayList<>(points.size());
        for (Point2 point : points) {
            result.add(new Point2(
                    (float) (point.x() * cos - point.y() * sin),
                    (float) (point.x() * sin + point.y() * cos)
            ));
        }
        return result;
    }

    static List<Point2> reversed(List<Point2> points) {
        List<Point2> result = new ArrayList<>(points);
        java.util.Collections.reverse(result);
        return result;
    }
}