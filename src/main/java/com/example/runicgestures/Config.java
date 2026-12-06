package com.example.runicgestures;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.DoubleValue SCORE_THRESHOLD = BUILDER
            .comment("Minimum $1 score for a gesture to be accepted.")
            .defineInRange("scoreThreshold", 0.75, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SCORE_MARGIN = BUILDER
            .comment("Minimum score lead over the second-best matching slot.")
            .defineInRange("scoreMargin", 0.08, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue DIRECTION_GATE_DEGREES = BUILDER
            .comment("Maximum allowed angle difference between the drawn gesture and the template.")
            .defineInRange("directionGateDegrees", 30.0, 0.0, 180.0);

    public static final ModConfigSpec.DoubleValue TRAIL_RADIUS = BUILDER
            .comment("Distance in blocks in front of the player where gesture trail particles spawn.")
            .defineInRange("trailRadius", 2.5, 0.5, 8.0);

    public static final ModConfigSpec.IntValue TRAIL_PARTICLE_DENSITY = BUILDER
            .comment("Number of particles spawned per trail sample each frame.")
            .defineInRange("trailParticleDensity", 1, 1, 8);

    public static final ModConfigSpec.BooleanValue DEBUG = BUILDER
            .comment("Log gesture scores and matching details.")
            .define("debug", false);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}