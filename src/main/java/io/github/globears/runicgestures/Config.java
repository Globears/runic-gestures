package io.github.globears.runicgestures;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.DoubleValue SCORE_THRESHOLD = BUILDER
            .comment("Minimum $1 score for a gesture to be accepted.")
            .defineInRange("scoreThreshold", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SCORE_MARGIN = BUILDER
            .comment("Minimum score lead over the second-best matching slot.")
            .defineInRange("scoreMargin", 0.00, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue DIRECTION_GATE_DEGREES = BUILDER
            .comment("Maximum allowed angle difference between the drawn gesture and the template.")
            .defineInRange("directionGateDegrees", 45.0, 0.0, 180.0);

    public static final ModConfigSpec.DoubleValue TAP_MAX_PATH_LENGTH = BUILDER
            .comment("Maximum stroke length in view degrees for a release to count as a \"tap\"",
                    "instead of a shape. Shorter strokes repeat the spell being cast (or the last",
                    "gesture spell). Raise it if short flicks are not recognized as gestures.")
            .defineInRange("tapMaxPathLength", 5.0, 0.0, 360.0);

    public static final ModConfigSpec.DoubleValue TRAIL_RADIUS = BUILDER
            .comment("Distance in blocks in front of the player where gesture trail particles spawn.")
            .defineInRange("trailRadius", 2.5, 0.5, 8.0);

    public static final ModConfigSpec.IntValue TRAIL_PARTICLE_DENSITY = BUILDER
            .comment("Number of particles spawned per accepted trail sample.")
            .defineInRange("trailParticleDensity", 1, 1, 8);

    public static final ModConfigSpec.BooleanValue DEBUG = BUILDER
            .comment("Log gesture scores and matching details.")
            .define("debug", false);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}