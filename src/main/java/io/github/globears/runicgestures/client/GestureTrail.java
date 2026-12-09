package io.github.globears.runicgestures.client;

import io.github.globears.runicgestures.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Client-only particle trail drawn while the gesture key is held.
 *
 * <p>Particles are spawned on a fixed-radius sphere in front of the eye
 * ({@code eye + look * trailRadius}) so the trail traces the view rotation, matching the
 * yaw/pitch stroke that recognition uses. They are intentionally spawned on the client only and
 * are allowed to be occluded by blocks; both are accepted design decisions.
 *
 * <p>Spawn positions are throttled by the angle between successive look directions so a fast
 * flick does not spawn a particle for every render frame.
 */
public final class GestureTrail {
    /** Minimum angle (degrees) between two spawned particles. */
    private static final double MIN_SPAWN_ANGLE_DEGREES = 1.0;
    private static final double MIN_SPAWN_DOT = Math.cos(Math.toRadians(MIN_SPAWN_ANGLE_DEGREES));

    private static boolean active;
    private static Vec3 lastDirection;

    public static void begin() {
        active = true;
        lastDirection = null;
    }

    public static void end() {
        active = false;
        lastDirection = null;
    }

    /**
     * Called once per accepted gesture sample (and once at the start of the stroke).
     */
    public static void sample(Player player) {
        if (!active) {
            return;
        }
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }

        Vec3 direction = player.getViewVector(1.0f);
        if (lastDirection != null && lastDirection.dot(direction) >= MIN_SPAWN_DOT) {
            return;
        }
        lastDirection = direction;

        Vec3 position = player.getEyePosition().add(direction.scale(Config.TRAIL_RADIUS.get()));
        int density = Config.TRAIL_PARTICLE_DENSITY.get();
        for (int i = 0; i < density; i++) {
            level.addParticle(ParticleTypes.ENCHANT,
                    position.x, position.y, position.z,
                    0.0, 0.0, 0.0);
        }
    }

    private GestureTrail() {
    }
}