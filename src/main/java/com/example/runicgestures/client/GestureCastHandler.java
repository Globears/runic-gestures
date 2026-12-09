package com.example.runicgestures.client;

import com.example.runicgestures.Config;
import com.example.runicgestures.RunicGestures;
import com.example.runicgestures.gesture.GestureLookup;
import com.example.runicgestures.gesture.GestureMatcher;
import com.example.runicgestures.gesture.GestureTemplate;
import com.example.runicgestures.gesture.Point2;
import com.example.runicgestures.network.GestureCastPacket;
import com.example.runicgestures.registry.ModDataComponents;
import com.example.runicgestures.registry.ModKeybinds;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import io.redspace.ironsspellbooks.api.spells.SpellSlot;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.gui.overlays.SpellWheelOverlay;
import io.redspace.ironsspellbooks.player.ClientMagicData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Client-side gesture casting state machine (M3).
 *
 * <p>Hold the gesture key to start sampling the view rotation once per render frame, release it to
 * match the stroke against the equipped spellbook's templates and send a
 * {@link GestureCastPacket}. Sampling uses the same canvas coordinate system as the rune drawing
 * table ({@code x = yaw delta}, right positive; {@code y = startPitch - pitch}, up positive).
 *
 * <p>The stroke is cancelled, without casting, when a screen opens, the spell wheel opens, the
 * player dies/leaves/is a spectator, or the world changes. Starting the stroke while Iron's is
 * already casting is allowed: the old cast keeps running while the stroke is drawn, and the server
 * applies vanilla quick-cast semantics on release (see {@link com.example.runicgestures.gesture.CastSwitchPolicy}).
 *
 * <p>A stroke held for less than {@link #TAP_MAX_HOLD_MS} milliseconds ("tap") repeats the spell
 * that is currently being cast (interrupting it) or the last spell cast with a gesture, instead of
 * being rejected. See {@link GestureLookup} and {@code finish(Minecraft)}.
 */
@EventBusSubscriber(modid = RunicGestures.MODID, value = Dist.CLIENT)
public final class GestureCastHandler {
    /** Minimum distance between two recorded samples, in view degrees (noise filter). */
    private static final double MIN_SAMPLE_DISTANCE = 0.25;
    private static final double MIN_SAMPLE_DISTANCE_SQR = MIN_SAMPLE_DISTANCE * MIN_SAMPLE_DISTANCE;
    /** Hold time in milliseconds below which the release counts as a tap, not as a shape. */
    private static final long TAP_MAX_HOLD_MS = 100L;
    /** Fewer samples than this is a tap, not a gesture; the start point counts as one. */
    private static final int MIN_SAMPLES = 4;
    private static final int MAX_SAMPLES = 4096;
    /** Looking steeper than this makes yaw tracking unreliable, so the stroke is discarded. */
    private static final float PITCH_LIMIT = 89.0f;

    private static boolean wasDown;
    private static boolean drawing;
    private static boolean pitchInvalidated;

    private static final List<Point2> samples = new ArrayList<>();
    private static float startPitch;
    /** Monotonic timestamp of the key press, used to measure how long the key was held. */
    private static long strokeStartNanos;
    private static float lastYaw;
    private static double accumulatedYaw;
    private static ClientLevel startLevel;
    private static Player startPlayer;
    /** Spell of the last successful gesture cast this session; target of a "tap" repeat. */
    private static String lastGestureSpellId;

    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean down = ModKeybinds.GESTURE_CAST.isDown();

        if (drawing) {
            // Check cancellations first: opening a screen calls KeyMapping.releaseAll(), so a
            // release caused by a screen must not be mistaken for a completed gesture.
            if (shouldCancel(minecraft)) {
                cancel();
            } else if (!down) {
                finish(minecraft);
            } else if (minecraft.player != null) {
                sample(minecraft.player);
            }
        } else if (down && !wasDown) {
            tryStart(minecraft);
        }

        wasDown = down;
    }

    /**
     * While drawing, swallow attack/use so a gesture flick does not punch or right-click.
     */
    @SubscribeEvent
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (drawing && (event.isAttack() || event.isUseItem())) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    // ------------------------------------------------------------------ start

    private static void tryStart(Minecraft minecraft) {
        Player player = minecraft.player;
        if (minecraft.screen != null || player == null || minecraft.level == null) {
            return;
        }
        if (SpellWheelOverlay.instance != null && SpellWheelOverlay.instance.active) {
            return;
        }
        if (!player.isAlive() || player.isDeadOrDying() || player.isSpectator()) {
            return;
        }

        ItemStack book = Utils.getPlayerSpellbookStack(player);
        if (book == null || book.isEmpty() || !ISpellContainer.isSpellContainer(book)) {
            message(player, "no_spellbook");
            return;
        }
        if (!hasEligibleTemplate(book)) {
            message(player, "no_gestures");
            return;
        }

        drawing = true;
        pitchInvalidated = false;
        strokeStartNanos = System.nanoTime();
        startPitch = player.getXRot();
        lastYaw = player.getYRot();
        accumulatedYaw = 0.0;
        samples.clear();
        samples.add(new Point2(0.0f, 0.0f));
        startLevel = minecraft.level;
        startPlayer = player;

        GestureTrail.begin();
        GestureTrail.sample(player);

        if (Config.DEBUG.get()) {
            RunicGestures.LOGGER.info("[gestures] recording started at yaw={} pitch={}",
                    lastYaw, startPitch);
        }
    }

    private static boolean hasEligibleTemplate(ItemStack book) {
        ISpellContainer container = ISpellContainer.get(book);
        if (container == null) {
            return false;
        }
        List<GestureTemplate> templates = ModDataComponents.get(book).templates();
        for (SpellSlot slot : container.getActiveSpells()) {
            SpellData data = slot.spellData();
            if (data == SpellData.EMPTY || data.getSpell() == null) {
                continue;
            }
            String spellId = data.getSpell().getSpellId();
            for (GestureTemplate template : templates) {
                if (template.slotIndex() == slot.index() && template.spellId().equals(spellId)) {
                    return true;
                }
            }
        }
        return false;
    }

    // ----------------------------------------------------------------- sample

    private static void sample(Player player) {
        float yaw = player.getYRot();
        float pitch = player.getXRot();

        if (Math.abs(pitch) >= PITCH_LIMIT) {
            pitchInvalidated = true;
        }

        // Accumulate yaw with wrap handling so crossing ±180° keeps a continuous stroke.
        accumulatedYaw += Mth.wrapDegrees(yaw - lastYaw);
        lastYaw = yaw;

        Point2 point = new Point2((float) accumulatedYaw, startPitch - pitch);
        if (!samples.isEmpty()) {
            Point2 last = samples.get(samples.size() - 1);
            double dx = point.x() - last.x();
            double dy = point.y() - last.y();
            if (dx * dx + dy * dy < MIN_SAMPLE_DISTANCE_SQR) {
                return;
            }
        }
        if (samples.size() >= MAX_SAMPLES) {
            return;
        }

        samples.add(point);
        GestureTrail.sample(player);
    }

    private static boolean shouldCancel(Minecraft minecraft) {
        if (minecraft.screen != null) {
            return true;
        }
        Player player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return true;
        }
        if (player != startPlayer || minecraft.level != startLevel) {
            return true;
        }
        if (!player.isAlive() || player.isDeadOrDying() || player.isRemoved()) {
            return true;
        }
        if (player.isSpectator()) {
            return true;
        }
        if (SpellWheelOverlay.instance != null && SpellWheelOverlay.instance.active) {
            return true;
        }
        // An ongoing cast is deliberately not a cancel reason: the server decides on release whether
        // the finished stroke interrupts that cast, switches to another spell, or casts normally.
        return false;
    }

    // ----------------------------------------------------------------- finish

    private static void finish(Minecraft minecraft) {
        List<Point2> stroke = List.copyOf(samples);
        boolean invalidPitch = pitchInvalidated;
        long heldMillis = (System.nanoTime() - strokeStartNanos) / 1_000_000L;
        Player player = minecraft.player;
        float finalYaw = player == null ? 0.0f : player.getYRot();
        float finalPitch = player == null ? 0.0f : player.getXRot();
        reset();

        if (player == null || minecraft.level == null) {
            return;
        }

        if (invalidPitch) {
            message(player, "pitch_limit");
            return;
        }

        ItemStack book = Utils.getPlayerSpellbookStack(player);
        if (book == null || book.isEmpty() || !ISpellContainer.isSpellContainer(book)) {
            message(player, "no_spellbook");
            return;
        }
        ISpellContainer container = ISpellContainer.get(book);
        if (container == null) {
            message(player, "no_gestures");
            return;
        }

        Map<Integer, String> currentSpellIds = new HashMap<>();
        for (SpellSlot slot : container.getActiveSpells()) {
            SpellData data = slot.spellData();
            if (data != SpellData.EMPTY && data.getSpell() != null) {
                currentSpellIds.put(slot.index(), data.getSpell().getSpellId());
            }
        }
        List<GestureTemplate> templates = ModDataComponents.get(book).templates();

        // Held for less than TAP_MAX_HOLD_MS: interpret it as "repeat the relevant spell"
        // (interrupt when casting, otherwise the last gesture spell). Never fall back to another
        // spell while casting: a tap during a cast must only ever mean "stop this one".
        // MIN_SAMPLES still guards the degenerate case of holding still for a long time, which
        // yields a single point and therefore cannot be matched as a shape either.
        boolean tap = heldMillis < TAP_MAX_HOLD_MS || stroke.size() < MIN_SAMPLES;
        if (tap) {
            repeatCast(minecraft, player, currentSpellIds, templates, finalYaw, finalPitch);
            return;
        }

        GestureMatcher.Settings settings = new GestureMatcher.Settings(
                Config.SCORE_THRESHOLD.get(),
                Config.SCORE_MARGIN.get(),
                Config.DIRECTION_GATE_DEGREES.get());
        GestureMatcher.Result result = GestureMatcher.match(
                stroke, templates, currentSpellIds, settings);

        if (result instanceof GestureMatcher.Success success) {
            if (minecraft.getConnection() == null) {
                return;
            }
            lastGestureSpellId = currentSpellIds.get(success.slotIndex());
            PacketDistributor.sendToServer(new GestureCastPacket(success.slotIndex(), finalYaw, finalPitch));
            if (Config.DEBUG.get()) {
                RunicGestures.LOGGER.info("[gestures] matched slot {} score={} second={} scores={}",
                        success.slotIndex(), success.score(), success.secondBestScore(), success.scores());
            }
        } else if (result instanceof GestureMatcher.Failure failure) {
            message(player, switch (failure.reason()) {
                case NO_GESTURES -> "no_gestures";
                case NO_MATCH -> "no_match";
                case AMBIGUOUS -> "ambiguous";
            });
            if (Config.DEBUG.get()) {
                RunicGestures.LOGGER.info("[gestures] no cast: {} best={} second={} scores={}",
                        failure.reason(), failure.bestScore(), failure.secondBestScore(), failure.scores());
            }
        }
    }

    private static void cancel() {
        reset();
    }

    /**
     * Sends a cast for the spell a tap refers to. While Iron's is casting, that is the spell being
     * cast (the server turns it into an interrupt). Otherwise it is the last spell cast with a
     * gesture (or a repeat that consumes the next recast segment, if one is active).
     */
    private static void repeatCast(Minecraft minecraft, Player player,
                                   Map<Integer, String> currentSpellIds,
                                   List<GestureTemplate> templates,
                                   float yaw, float pitch) {
        boolean casting = ClientMagicData.isCasting();
        String spellId = casting ? ClientMagicData.getCastingSpellId() : lastGestureSpellId;

        int slot = GestureLookup.findSlotForSpell(currentSpellIds, templates, spellId);
        if (slot < 0) {
            // While casting this is deliberately terminal: tapping a spell that has no gesture (or
            // is not in the equipped book) must not switch to some other spell.
            message(player, "too_short");
            return;
        }
        if (minecraft.getConnection() == null) {
            return;
        }

        PacketDistributor.sendToServer(new GestureCastPacket(slot, yaw, pitch));
        if (Config.DEBUG.get()) {
            RunicGestures.LOGGER.info("[gestures] tap repeat: slot={} spell={} casting={}",
                    slot, spellId, casting);
        }
    }

    private static void reset() {
        drawing = false;
        pitchInvalidated = false;
        samples.clear();
        accumulatedYaw = 0.0;
        startLevel = null;
        startPlayer = null;
        GestureTrail.end();
    }

    private static void message(Player player, String key) {
        player.displayClientMessage(Component.translatable("message.runic_gestures." + key), true);
    }

    private GestureCastHandler() {
    }
}